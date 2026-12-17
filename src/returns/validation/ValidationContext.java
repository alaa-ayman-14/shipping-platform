package returns.validation;

import auth.User;
import returns.ClaimType;
import returns.ReturnReason;
import shipments.Shipment;
import tracking.TrackingEvent;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * Immutable context passed along the {@link ReturnClaimValidationHandler} chain
 * for either a return request or a claim submission.
 */
public class ValidationContext {
    public enum RequestKind { RETURN, CLAIM }

    private final RequestKind kind;
    private final Shipment shipment;
    private final User requester;
    private final LocalDateTime requestTime;
    private final boolean hasActiveReturn;
    private final boolean hasDuplicateOpenClaim;
    private final List<TrackingEvent> trackingHistory;

    private final ReturnReason returnReason;
    private final String comments;

    private final ClaimType claimType;
    private final String claimDescription;

    private ValidationContext(
            RequestKind kind,
            Shipment shipment,
            User requester,
            LocalDateTime requestTime,
            boolean hasActiveReturn,
            boolean hasDuplicateOpenClaim,
            List<TrackingEvent> trackingHistory,
            ReturnReason returnReason,
            String comments,
            ClaimType claimType,
            String claimDescription
    ) {
        this.kind = kind;
        this.shipment = shipment;
        this.requester = requester;
        this.requestTime = (requestTime != null) ? requestTime : LocalDateTime.now();
        this.hasActiveReturn = hasActiveReturn;
        this.hasDuplicateOpenClaim = hasDuplicateOpenClaim;
        this.trackingHistory = (trackingHistory != null) ? trackingHistory : Collections.emptyList();
        this.returnReason = returnReason;
        this.comments = comments;
        this.claimType = claimType;
        this.claimDescription = claimDescription;
    }

    public static ValidationContext forReturn(
            Shipment shipment,
            User requester,
            ReturnReason reason,
            String comments,
            boolean hasActiveReturn,
            List<TrackingEvent> trackingHistory,
            LocalDateTime requestTime
    ) {
        return new ValidationContext(
                RequestKind.RETURN, shipment, requester, requestTime,
                hasActiveReturn, false, trackingHistory,
                reason, comments, null, null
        );
    }

    public static ValidationContext forClaim(
            Shipment shipment,
            User requester,
            ClaimType claimType,
            String description,
            boolean hasDuplicateOpenClaim,
            List<TrackingEvent> trackingHistory,
            LocalDateTime requestTime
    ) {
        return new ValidationContext(
                RequestKind.CLAIM, shipment, requester, requestTime,
                false, hasDuplicateOpenClaim, trackingHistory,
                null, null, claimType, description
        );
    }

    public RequestKind getKind() { return kind; }
    public Shipment getShipment() { return shipment; }
    public User getRequester() { return requester; }
    public LocalDateTime getRequestTime() { return requestTime; }
    public boolean hasActiveReturn() { return hasActiveReturn; }
    public boolean hasDuplicateOpenClaim() { return hasDuplicateOpenClaim; }
    public List<TrackingEvent> getTrackingHistory() { return trackingHistory; }
    public ReturnReason getReturnReason() { return returnReason; }
    public String getComments() { return comments; }
    public ClaimType getClaimType() { return claimType; }
    public String getClaimDescription() { return claimDescription; }
}
