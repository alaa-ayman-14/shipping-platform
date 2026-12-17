package returns;

import auth.Role;
import auth.User;
import dispatch.DispatchInvoker;
import dispatch.PickupRequest;
import returns.validation.ReturnClaimValidationException;
import returns.validation.ReturnClaimValidationHandler;
import returns.validation.ValidationContext;
import returns.validation.ValidationResult;
import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;
import tracking.TrackingService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Application service managing Returns and Claims:
 * <ul>
 *     <li>Runs {@link ReturnClaimValidationHandler} chains on every return/claim submission.</li>
 *     <li>Schedules reverse pickup requests via {@link DispatchInvoker} upon return approval.</li>
 *     <li>Synchronizes completed returns with {@link TrackingService} (State + Observer patterns).</li>
 *     <li>Enforces role-based authorization for customer submissions and staff reviews.</li>
 * </ul>
 */
public class ReturnClaimService {
    public static final int DEFAULT_RETURN_WINDOW_DAYS = 14;
    public static final int DEFAULT_CLAIM_WINDOW_DAYS = 30;
    private static final DateTimeFormatter SLOT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final TrackingService trackingService;
    private final DispatchInvoker dispatchInvoker;
    private final ReturnClaimValidationHandler returnValidationChain;
    private final ReturnClaimValidationHandler claimValidationChain;

    private final List<ReturnRequest> returnRequests = new ArrayList<>();
    private final List<Claim> claims = new ArrayList<>();
    private int returnCounter = 1001;
    private int claimCounter = 1001;

    public ReturnClaimService(TrackingService trackingService, DispatchInvoker dispatchInvoker) {
        this(
                trackingService,
                dispatchInvoker,
                ReturnClaimValidationHandler.buildDefaultReturnChain(DEFAULT_RETURN_WINDOW_DAYS),
                ReturnClaimValidationHandler.buildDefaultClaimChain(DEFAULT_CLAIM_WINDOW_DAYS)
        );
    }

    public ReturnClaimService(
            TrackingService trackingService,
            DispatchInvoker dispatchInvoker,
            ReturnClaimValidationHandler returnValidationChain,
            ReturnClaimValidationHandler claimValidationChain
    ) {
        this.trackingService = trackingService;
        this.dispatchInvoker = dispatchInvoker;
        this.returnValidationChain = returnValidationChain;
        this.claimValidationChain = claimValidationChain;
    }

    // --- Returns Workflow ---

    public List<Shipment> getEligibleShipmentsForReturn(User user) {
        if (user == null) {
            return List.of();
        }
        List<Shipment> eligible = new ArrayList<>();
        for (Shipment shipment : trackingService.getAllTrackedShipments()) {
            ValidationContext ctx = ValidationContext.forReturn(
                    shipment,
                    user,
                    ReturnReason.NO_LONGER_NEEDED,
                    "Eligibility pre-check",
                    hasActiveReturn(shipment.getShipmentId()),
                    trackingService.getTrackingTimeline(shipment.getShipmentId()),
                    LocalDateTime.now()
            );
            if (returnValidationChain.validate(ctx).isValid()) {
                eligible.add(shipment);
            }
        }
        return Collections.unmodifiableList(eligible);
    }

    public ValidationResult validateReturnRequest(
            String shipmentIdOrTracking,
            User requester,
            ReturnReason reason,
            String comments,
            LocalDateTime requestTime
    ) {
        Shipment shipment = safeFindShipment(shipmentIdOrTracking);
        boolean activeReturn = (shipment != null) && hasActiveReturn(shipment.getShipmentId());
        List<TrackingEvent> history = (shipment != null)
                ? trackingService.getTrackingTimeline(shipment.getShipmentId())
                : List.of();

        ValidationContext context = ValidationContext.forReturn(
                shipment, requester, reason, comments, activeReturn, history, requestTime
        );
        return returnValidationChain.validate(context);
    }

    public ReturnRequest submitReturn(
            String shipmentIdOrTracking,
            User requester,
            ReturnReason reason,
            String comments
    ) {
        return submitReturn(shipmentIdOrTracking, requester, reason, comments, LocalDateTime.now());
    }

    public ReturnRequest submitReturn(
            String shipmentIdOrTracking,
            User requester,
            ReturnReason reason,
            String comments,
            LocalDateTime requestTime
    ) {
        ValidationResult result = validateReturnRequest(shipmentIdOrTracking, requester, reason, comments, requestTime);
        if (!result.isValid()) {
            throw new ReturnClaimValidationException(result.getFailedHandlerName(), result.getMessage());
        }

        Shipment shipment = trackingService.findShipment(shipmentIdOrTracking);
        String returnId = "RET-" + (returnCounter++);
        ReturnRequest req = new ReturnRequest(
                returnId,
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                requester.getUserId(),
                requester.getName(),
                reason,
                comments.trim(),
                requestTime
        );
        returnRequests.add(req);
        return req;
    }

    public ReturnRequest approveReturn(String returnId, User reviewer, String notes) {
        requireReturnStaff(reviewer, "approve return requests");
        ReturnRequest req = findReturnById(returnId);
        if (req.getStatus() != ReturnStatus.REQUESTED) {
            throw new IllegalStateException("Only REQUESTED returns can be approved (current: " + req.getStatus() + ").");
        }

        req.setReviewedBy(reviewer.getName());
        req.setResolutionNotes((notes == null || notes.isBlank())
                ? "Approved for reverse courier pickup."
                : notes.trim());

        // Connect return approval to existing Dispatch/Pickup queue by scheduling a reverse pickup
        Shipment originalShipment = trackingService.findShipment(req.getShipmentId());
        String pickupId = "RET-PCK-" + returnId.substring(4);
        String pickupSlot = LocalDateTime.now().plusDays(1).format(SLOT_FMT) + " 11:00";

        PickupRequest reversePickup = new PickupRequest(
                pickupId,
                originalShipment.getShipmentId(),
                originalShipment.getRecipientAddress(), // Customer return origin
                originalShipment.getSenderAddress(),    // Merchant return destination
                originalShipment.getTotalWeightKg(),
                pickupSlot
        );
        dispatchInvoker.addPickup(reversePickup);
        req.setReturnPickupId(pickupId);
        req.setStatus(ReturnStatus.PICKUP_SCHEDULED);
        return req;
    }

    public ReturnRequest rejectReturn(String returnId, User reviewer, String notes) {
        requireReturnStaff(reviewer, "reject return requests");
        ReturnRequest req = findReturnById(returnId);
        if (req.getStatus() != ReturnStatus.REQUESTED) {
            throw new IllegalStateException("Only REQUESTED returns can be rejected (current: " + req.getStatus() + ").");
        }
        if (notes == null || notes.trim().isEmpty()) {
            throw new IllegalArgumentException("Please provide rejection notes explaining why the return was declined.");
        }
        req.setReviewedBy(reviewer.getName());
        req.setResolutionNotes(notes.trim());
        req.setStatus(ReturnStatus.REJECTED);
        return req;
    }

    public ReturnRequest completeReturn(String returnId, User reviewer, String notes) {
        requireReturnStaff(reviewer, "complete return processing");
        ReturnRequest req = findReturnById(returnId);
        if (req.getStatus() != ReturnStatus.APPROVED && req.getStatus() != ReturnStatus.PICKUP_SCHEDULED) {
            throw new IllegalStateException("Return must be Approved/Pickup Scheduled before completion.");
        }

        Shipment shipment = trackingService.findShipment(req.getShipmentId());
        if (shipment.getState().canTransitionTo(ShipmentStatus.RETURNED)) {
            trackingService.updateShipmentStatus(
                    shipment.getShipmentId(),
                    ShipmentStatus.RETURNED,
                    shipment.getSenderAddress().getCity() + " Return Hub",
                    "Return " + req.getReturnId() + " completed via " + shipment.getCourierName(),
                    true,
                    LocalDateTime.now()
            );
        }

        req.setReviewedBy(reviewer.getName());
        if (notes != null && !notes.isBlank()) {
            req.setResolutionNotes(notes.trim());
        }
        req.setStatus(ReturnStatus.COMPLETED);
        return req;
    }

    // --- Claims Workflow ---

    public ValidationResult validateClaimSubmission(
            String shipmentIdOrTracking,
            User requester,
            ClaimType claimType,
            String description,
            LocalDateTime requestTime
    ) {
        Shipment shipment = safeFindShipment(shipmentIdOrTracking);
        boolean duplicate = (shipment != null) && hasOpenClaimOfType(shipment.getShipmentId(), claimType);
        List<TrackingEvent> history = (shipment != null)
                ? trackingService.getTrackingTimeline(shipment.getShipmentId())
                : List.of();

        ValidationContext context = ValidationContext.forClaim(
                shipment, requester, claimType, description, duplicate, history, requestTime
        );
        return claimValidationChain.validate(context);
    }

    public Claim submitClaim(
            String shipmentIdOrTracking,
            User requester,
            ClaimType claimType,
            String description
    ) {
        return submitClaim(shipmentIdOrTracking, requester, claimType, description, LocalDateTime.now());
    }

    public Claim submitClaim(
            String shipmentIdOrTracking,
            User requester,
            ClaimType claimType,
            String description,
            LocalDateTime requestTime
    ) {
        ValidationResult result = validateClaimSubmission(
                shipmentIdOrTracking, requester, claimType, description, requestTime);
        if (!result.isValid()) {
            throw new ReturnClaimValidationException(result.getFailedHandlerName(), result.getMessage());
        }

        Shipment shipment = trackingService.findShipment(shipmentIdOrTracking);
        String claimId = "CLM-" + (claimCounter++);
        Claim claim = new Claim(
                claimId,
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                requester.getUserId(),
                requester.getName(),
                claimType,
                description.trim(),
                requestTime
        );
        claims.add(claim);
        return claim;
    }

    public Claim markClaimUnderReview(String claimId, User reviewer) {
        requireClaimStaff(reviewer, "review claims");
        Claim claim = findClaimById(claimId);
        if (claim.getStatus() != ClaimStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED claims can be moved to UNDER_REVIEW.");
        }
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        claim.setReviewedBy(reviewer.getName());
        return claim;
    }

    public Claim approveClaim(String claimId, User reviewer, String resolutionDetails, double compensationAmount) {
        requireClaimStaff(reviewer, "approve claims");
        Claim claim = findClaimById(claimId);
        if (claim.getStatus() == ClaimStatus.APPROVED || claim.getStatus() == ClaimStatus.REJECTED) {
            throw new IllegalStateException("Claim " + claimId + " is already finalized (" + claim.getStatus() + ").");
        }
        if (resolutionDetails == null || resolutionDetails.trim().isEmpty()) {
            throw new IllegalArgumentException("Resolution details are required when approving a claim.");
        }
        if (compensationAmount < 0) {
            throw new IllegalArgumentException("Compensation amount cannot be negative.");
        }

        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedBy(reviewer.getName());
        claim.setResolutionDetails(resolutionDetails.trim());
        claim.setCompensationAmount(compensationAmount);
        claim.setResolvedAt(LocalDateTime.now());
        return claim;
    }

    public Claim rejectClaim(String claimId, User reviewer, String resolutionDetails) {
        requireClaimStaff(reviewer, "reject claims");
        Claim claim = findClaimById(claimId);
        if (claim.getStatus() == ClaimStatus.APPROVED || claim.getStatus() == ClaimStatus.REJECTED) {
            throw new IllegalStateException("Claim " + claimId + " is already finalized (" + claim.getStatus() + ").");
        }
        if (resolutionDetails == null || resolutionDetails.trim().isEmpty()) {
            throw new IllegalArgumentException("Resolution details are required when rejecting a claim.");
        }

        claim.setStatus(ClaimStatus.REJECTED);
        claim.setReviewedBy(reviewer.getName());
        claim.setResolutionDetails(resolutionDetails.trim());
        claim.setCompensationAmount(0.0);
        claim.setResolvedAt(LocalDateTime.now());
        return claim;
    }

    // --- Queries & Helpers ---

    public List<ReturnRequest> getReturnRequestsForUser(User user) {
        if (user == null) {
            return List.of();
        }
        if (user.getRole() != Role.CUSTOMER) {
            return Collections.unmodifiableList(returnRequests);
        }
        List<ReturnRequest> own = new ArrayList<>();
        for (ReturnRequest req : returnRequests) {
            if (req.getRequestedByUserId().equalsIgnoreCase(user.getUserId())) {
                own.add(req);
            }
        }
        return Collections.unmodifiableList(own);
    }

    public List<Claim> getClaimsForUser(User user) {
        if (user == null) {
            return List.of();
        }
        if (user.getRole() != Role.CUSTOMER) {
            return Collections.unmodifiableList(claims);
        }
        List<Claim> own = new ArrayList<>();
        for (Claim claim : claims) {
            if (claim.getSubmittedByUserId().equalsIgnoreCase(user.getUserId())) {
                own.add(claim);
            }
        }
        return Collections.unmodifiableList(own);
    }

    public ReturnRequest findReturnById(String returnId) {
        return returnRequests.stream()
                .filter(r -> r.getReturnId().equalsIgnoreCase(returnId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Return request not found: " + returnId));
    }

    public Claim findClaimById(String claimId) {
        return claims.stream()
                .filter(c -> c.getClaimId().equalsIgnoreCase(claimId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Claim not found: " + claimId));
    }

    public boolean canReviewReturns(User user) {
        if (user == null) return false;
        Role role = user.getRole();
        return role == Role.ADMIN || role == Role.MERCHANT || role == Role.DISPATCHER;
    }

    public boolean canReviewClaims(User user) {
        if (user == null) return false;
        Role role = user.getRole();
        return role == Role.ADMIN || role == Role.MERCHANT;
    }

    private void requireReturnStaff(User user, String action) {
        if (user == null) {
            throw new SecurityException("Access denied: No user is logged in.");
        }
        if (!canReviewReturns(user)) {
            throw new SecurityException("Access denied for " + user.getRole()
                    + ": Only Admins, Merchants, or Dispatchers can " + action + ".");
        }
    }

    private void requireClaimStaff(User user, String action) {
        if (user == null) {
            throw new SecurityException("Access denied: No user is logged in.");
        }
        if (!canReviewClaims(user)) {
            throw new SecurityException("Access denied for " + user.getRole()
                    + ": Only Admins or Merchants can " + action + ".");
        }
    }

    private boolean hasActiveReturn(String shipmentId) {
        for (ReturnRequest r : returnRequests) {
            if (r.getShipmentId().equalsIgnoreCase(shipmentId)
                    && r.getStatus() != ReturnStatus.REJECTED) {
                return true;
            }
        }
        return false;
    }

    private boolean hasOpenClaimOfType(String shipmentId, ClaimType claimType) {
        if (claimType == null) return false;
        for (Claim c : claims) {
            if (c.getShipmentId().equalsIgnoreCase(shipmentId)
                    && c.getClaimType() == claimType
                    && c.getStatus() != ClaimStatus.REJECTED) {
                return true;
            }
        }
        return false;
    }

    private Shipment safeFindShipment(String idOrTracking) {
        try {
            return trackingService.findShipment(idOrTracking);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
