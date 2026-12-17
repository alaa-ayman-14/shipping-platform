package facade;

import auth.User;
import dispatch.PickupRequest;
import returns.*;
import returns.validation.ReturnClaimValidationException;
import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;
import tracking.observer.ShipmentObserver;

//import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Comprehensive automated verification suite covering all required scenarios across
 * Tracking (Adapter, State, Observer), Returns & Claims (Chain of Responsibility),
 * Dispatch/Pickup integration, and Role Permissions (Proxy / Service guards).
 */
public class IntegrationVerificationRunner {
    private static int passed = 0;

    public static void main(String[] args) {
        System.out.println("=== Running Integration Verification Suite ===\n");

        testTrackingAdaptersAndTimeline();
        testStateTransitionsAndObserverNotifications();
        testDispatchPickupSyncWithTracking();
        testReturnsAndChainOfResponsibility();
        testClaimsAndRolePermissions();

        System.out.println("\nALL " + passed + " ASSERTIONS PASSED SUCCESSFULLY.");
    }

    private static void testTrackingAdaptersAndTimeline() {
        ShippingPlatformFacade facade = new ShippingPlatformFacade();

        // 1. Track existing shipment by both ID and tracking number
        Shipment byId = facade.trackShipment("SHP-2001");
        Shipment byTrk = facade.trackShipment("FED-2001DEMO");
        assertTrue(byId == byTrk, "Lookup by shipmentId and trackingNumber must return the same Shipment");
        assertTrue(byId.getStatus() == ShipmentStatus.DELIVERED, "SHP-2001 must be DELIVERED");

        // 2 & 3. Two+ different adapters converting distinct formats into unified TrackingEvent
        assertTrue(facade.getTrackingProviderName("FedEx").contains("FedEx"), "FedEx adapter selected");
        assertTrue(facade.getTrackingProviderName("DHL Express").contains("DHL"), "DHL adapter selected");
        assertTrue(facade.getTrackingProviderName("Aramex").contains("Aramex"), "Aramex adapter selected");

        List<TrackingEvent> dhlTimeline = facade.getTrackingTimeline("DHL-2002DEMO");
        assertTrue(dhlTimeline.size() >= 4, "DHL timeline should include creation + 3 raw events");
        assertTrue(dhlTimeline.get(dhlTimeline.size() - 1).getRawCarrierCode().equals("DHL:OH_HOLD"),
                "DHL raw carrier code should be preserved");

        List<TrackingEvent> dhlExceptions = facade.getDeliveryExceptions("SHP-2002");
        assertTrue(!dhlExceptions.isEmpty(), "DHL delay hold must be flagged as a delivery exception");

        List<TrackingEvent> aramexExceptions = facade.getDeliveryExceptions("ARA-2003DEMO");
        assertTrue(!aramexExceptions.isEmpty()
                        && aramexExceptions.get(0).getRawCarrierCode().equals("ARX:601"),
                "Aramex 601 failure must be flagged as delivery exception");

        // Check chronological sorting
        for (int i = 1; i < dhlTimeline.size(); i++) {
            assertTrue(!dhlTimeline.get(i).getTimestamp().isBefore(dhlTimeline.get(i - 1).getTimestamp()),
                    "Tracking timeline must be chronologically ordered");
        }
        System.out.println("[PASS] Tracking lookups, multi-carrier adapters, exceptions, and timeline sorting.");
    }

    private static void testStateTransitionsAndObserverNotifications() {
        ShippingPlatformFacade facade = new ShippingPlatformFacade();
        facade.login("dispatcher@ship.com", "1234");

        // Register a dynamic observer without modifying Shipment
        List<ShipmentStatus> observedStatuses = new ArrayList<>();
        ShipmentObserver testObserver = update -> observedStatuses.add(update.getNewStatus());
        facade.registerTrackingObserver(testObserver);

        // Invalid transition from CREATED directly to DELIVERED must be rejected
        boolean rejected = false;
        try {
            facade.updateShipmentStatus("SHP-1001", ShipmentStatus.DELIVERED, "Cairo", "Skip steps", false);
        } catch (IllegalStateException ex) {
            rejected = true;
        }
        assertTrue(rejected, "CREATED -> DELIVERED must be rejected by State pattern");
        assertTrue(facade.trackShipment("SHP-1001").getStatus() == ShipmentStatus.CREATED,
                "Rejected transition must not mutate shipment state");

        // Valid transition sequence
        facade.updateShipmentStatus("SHP-1001", ShipmentStatus.PICKED_UP, "Maadi", "Picked up", false);
        facade.updateShipmentStatus("SHP-1001", ShipmentStatus.IN_TRANSIT, "Cairo Hub", "In transit", false);
        facade.updateShipmentStatus("SHP-1001", ShipmentStatus.OUT_FOR_DELIVERY, "Nasr City", "With courier", false);
        facade.updateShipmentStatus("SHP-1001", ShipmentStatus.DELIVERED, "Nasr City", "Delivered", false);

        assertTrue(observedStatuses.equals(List.of(
                ShipmentStatus.PICKED_UP,
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.DELIVERED
        )), "Custom observer must receive all 4 valid state transitions");

        // CustomerNotificationService must have notifications for SHP-1001
        assertTrue(facade.getNotificationsForShipment("SHP-1001").size() >= 4,
                "CustomerNotificationService must receive notifications automatically");

        // Invalid transition from DELIVERED -> IN_TRANSIT must be rejected
        boolean rejectedAfterDelivery = false;
        try {
            facade.updateShipmentStatus("SHP-1001", ShipmentStatus.IN_TRANSIT, "Hub", "Invalid", false);
        } catch (IllegalStateException ex) {
            rejectedAfterDelivery = true;
        }
        assertTrue(rejectedAfterDelivery, "DELIVERED -> IN_TRANSIT must be rejected by DeliveredState");

        System.out.println("[PASS] State transition validation and automatic Observer notifications.");
    }

    private static void testDispatchPickupSyncWithTracking() {
        ShippingPlatformFacade facade = new ShippingPlatformFacade();
        facade.login("dispatcher@ship.com", "1234");

        // Confirming PCK-1002 in Dispatch should transition SHP-1002 from CREATED -> PICKED_UP
        facade.confirmPickup("PCK-1002");
        assertTrue(facade.trackShipment("SHP-1002").getStatus() == ShipmentStatus.PICKED_UP,
                "Confirming PCK-1002 should move SHP-1002 to PICKED_UP");

        System.out.println("[PASS] Dispatch pickup confirmation synchronized with Tracking state.");
    }

    private static void testReturnsAndChainOfResponsibility() {
        ShippingPlatformFacade facade = new ShippingPlatformFacade();
        User customer = facade.login("customer@ship.com", "1234");

        // 1. Eligible shipments includes SHP-2001, excludes SHP-2002 (IN_TRANSIT) and SHP-2004 (>14 days)
        List<Shipment> eligible = facade.getEligibleShipmentsForReturn();
        assertTrue(eligible.stream().anyMatch(s -> s.getShipmentId().equals("SHP-2001")),
                "SHP-2001 must be eligible for return");
        assertTrue(eligible.stream().noneMatch(s -> s.getShipmentId().equals("SHP-2002")),
                "SHP-2002 must not be eligible for return");
        assertTrue(eligible.stream().noneMatch(s -> s.getShipmentId().equals("SHP-2004")),
                "SHP-2004 (>14 days) must not be eligible for return");

        // 2. Reject return on ineligible status -> must stop at ShipmentStatusHandler
        try {
            facade.submitReturnRequest("SHP-2002", ReturnReason.NO_LONGER_NEEDED, "Please cancel");
            throw new AssertionError("Expected ShipmentStatusHandler failure");
        } catch (ReturnClaimValidationException ex) {
            assertTrue("ShipmentStatusHandler".equals(ex.getFailedHandlerName()),
                    "Expected ShipmentStatusHandler, got " + ex.getFailedHandlerName());
        }

        // 3. Reject return outside return window -> must stop at ReturnWindowHandler
        try {
            facade.submitReturnRequest("SHP-2004", ReturnReason.NO_LONGER_NEEDED, "Bought 3 weeks ago");
            throw new AssertionError("Expected ReturnWindowHandler failure");
        } catch (ReturnClaimValidationException ex) {
            assertTrue("ReturnWindowHandler".equals(ex.getFailedHandlerName()),
                    "Expected ReturnWindowHandler, got " + ex.getFailedHandlerName());
        }

        // 4. Reject return with empty comments -> must stop at ReturnReasonHandler
        try {
            facade.submitReturnRequest("SHP-2001", ReturnReason.DAMAGED_IN_TRANSIT, "   ");
            throw new AssertionError("Expected ReturnReasonHandler failure");
        } catch (ReturnClaimValidationException ex) {
            assertTrue("ReturnReasonHandler".equals(ex.getFailedHandlerName()),
                    "Expected ReturnReasonHandler, got " + ex.getFailedHandlerName());
        }

        // 5. Submit valid return request
        ReturnRequest ret = facade.submitReturnRequest("SHP-2001", ReturnReason.DAMAGED_IN_TRANSIT, "Box corner crushed on arrival.");
        assertTrue(ret.getStatus() == ReturnStatus.REQUESTED, "New return should be REQUESTED");

        // 6. Customer cannot approve return (role permission)
        boolean customerBlocked = false;
        try {
            facade.approveReturnRequest(ret.getReturnId(), "Self-approve");
        } catch (SecurityException ex) {
            customerBlocked = true;
        }
        assertTrue(customerBlocked, "Customer must not be allowed to approve returns");

        // 7. Admin approves return -> schedules reverse pickup in DispatchInvoker -> completes return -> Shipment becomes RETURNED
        facade.login("admin@ship.com", "1234");
        ReturnRequest approved = facade.approveReturnRequest(ret.getReturnId(), "Approved for pickup");
        assertTrue(approved.getStatus() == ReturnStatus.PICKUP_SCHEDULED, "Approved return should schedule pickup");
        assertTrue(approved.getReturnPickupId() != null, "Reverse pickup ID must be populated");
        List<PickupRequest> allPickups = facade.getAllPickups();
        assertTrue(allPickups.stream().anyMatch(p -> p.getPickupId().equals(approved.getReturnPickupId())),
                "Reverse pickup must exist in DispatchInvoker queue");

        facade.completeReturnRequest(approved.getReturnId(), "Returned to warehouse");
        assertTrue(facade.trackShipment("SHP-2001").getStatus() == ShipmentStatus.RETURNED,
                "Completed return must transition shipment to RETURNED");

        // Terminal state check: RETURNED -> DELIVERED must fail
        boolean terminalBlocked = false;
        try {
            facade.updateShipmentStatus("SHP-2001", ShipmentStatus.DELIVERED, "Cairo", "Invalid", false);
        } catch (IllegalStateException ex) {
            terminalBlocked = true;
        }
        assertTrue(terminalBlocked, "RETURNED is terminal and must reject transitions");

        // 8. Reject another return as staff
        facade.login("dispatcher@ship.com", "1234");
        facade.confirmPickup("PCK-1002");
        facade.updateShipmentStatus("SHP-1002", ShipmentStatus.IN_TRANSIT, "Giza", "In transit", false);
        facade.updateShipmentStatus("SHP-1002", ShipmentStatus.OUT_FOR_DELIVERY, "Cairo", "OFD", false);
        facade.updateShipmentStatus("SHP-1002", ShipmentStatus.DELIVERED, "Cairo", "Delivered", false);

        facade.login("customer@ship.com", "1234");
        ReturnRequest secondRet = facade.submitReturnRequest("SHP-1002", ReturnReason.WRONG_ITEM_DELIVERED, "Wrong model inside.");
        facade.login("merchant@ship.com", "1234");
        ReturnRequest rejectedRet = facade.rejectReturnRequest(secondRet.getReturnId(), "Serial number does not match order.");
        assertTrue(rejectedRet.getStatus() == ReturnStatus.REJECTED, "Merchant should be able to reject return");

        // Verify customer object still used cleanly
        assertTrue(customer.getUserId().equals("USR-3"), "Customer identity preserved");
        System.out.println("[PASS] Returns eligibility, Chain of Responsibility stopping points, reverse pickup, and approvals/rejections.");
    }

    private static void testClaimsAndRolePermissions() {
        ShippingPlatformFacade facade = new ShippingPlatformFacade();

        // Customer submits all 3 claim types on appropriate shipments
        facade.login("customer@ship.com", "1234");
        Claim damaged = facade.submitClaim("SHP-2001", ClaimType.DAMAGED_PARCEL, "Outer packaging torn and item scratched.");
        Claim lost = facade.submitClaim("SHP-2003", ClaimType.LOST_SHIPMENT, "No courier contact after failed delivery attempt.");
        Claim late = facade.submitClaim("SHP-2002", ClaimType.LATE_DELIVERY, "Delayed more than 24 hours at customs hub.");

        assertTrue(damaged.getStatus() == ClaimStatus.SUBMITTED, "Damaged claim submitted");
        assertTrue(lost.getStatus() == ClaimStatus.SUBMITTED, "Lost claim submitted");
        assertTrue(late.getStatus() == ClaimStatus.SUBMITTED, "Late claim submitted");

        // Invalid claim type vs state: LOST_SHIPMENT on DELIVERED SHP-2001 must stop at ClaimTypeEligibilityHandler
        try {
            facade.submitClaim("SHP-2001", ClaimType.LOST_SHIPMENT, "Trying lost claim on delivered shipment.");
            throw new AssertionError("Expected ClaimTypeEligibilityHandler failure");
        } catch (ReturnClaimValidationException ex) {
            assertTrue("ClaimTypeEligibilityHandler".equals(ex.getFailedHandlerName()),
                    "Expected ClaimTypeEligibilityHandler, got " + ex.getFailedHandlerName());
        }

        // Dispatcher cannot file claims (Proxy check) and cannot approve claims
        facade.login("dispatcher@ship.com", "1234");
        boolean dispatcherSubmitBlocked = false;
        try {
            facade.submitClaim("SHP-2002", ClaimType.LATE_DELIVERY, "Dispatcher attempting claim");
        } catch (SecurityException ex) {
            dispatcherSubmitBlocked = true;
        }
        assertTrue(dispatcherSubmitBlocked, "Dispatcher must be blocked from filing claims");

        boolean dispatcherApproveBlocked = false;
        try {
            facade.approveClaim(damaged.getClaimId(), "Dispatcher approval", 50.0);
        } catch (SecurityException ex) {
            dispatcherApproveBlocked = true;
        }
        assertTrue(dispatcherApproveBlocked, "Dispatcher must be blocked from approving claims");

        // Customer cannot approve or reject claims
        facade.login("customer@ship.com", "1234");
        boolean customerResolveBlocked = false;
        try {
            facade.approveClaim(damaged.getClaimId(), "Self-refund", 100.0);
        } catch (SecurityException ex) {
            customerResolveBlocked = true;
        }
        assertTrue(customerResolveBlocked, "Customer must be blocked from approving claims");

        // Admin reviews and approves damaged claim; Merchant rejects lost claim with resolution details
        facade.login("admin@ship.com", "1234");
        facade.markClaimUnderReview(damaged.getClaimId());
        assertTrue(damaged.getStatus() == ClaimStatus.UNDER_REVIEW, "Claim moved to UNDER_REVIEW");
        facade.approveClaim(damaged.getClaimId(), "Verified photo evidence; full compensation issued.", 95.0);
        assertTrue(damaged.getStatus() == ClaimStatus.APPROVED && damaged.getCompensationAmount() == 95.0,
                "Claim approved with compensation");

        facade.login("merchant@ship.com", "1234");
        facade.rejectClaim(lost.getClaimId(), "Parcel located at Nasr City depot and scheduled for redelivery.");
        assertTrue(lost.getStatus() == ClaimStatus.REJECTED && lost.getResolutionDetails().contains("located"),
                "Claim rejected with resolution details");

        System.out.println("[PASS] Damaged, Lost, and Late Delivery claims, resolution lifecycle, and role permissions.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
        passed++;
    }
}
