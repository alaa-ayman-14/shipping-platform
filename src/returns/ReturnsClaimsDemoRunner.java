package returns;

import auth.User;
import facade.ShippingPlatformFacade;

/**
 * Runnable demonstration for Returns & Claims management and the Chain of Responsibility validation pipeline.
 */
public class ReturnsClaimsDemoRunner {
    public static void main(String[] args) {
        System.out.println("=== Cartage: Returns & Claims Demo (Chain of Responsibility) ===\n");

        ShippingPlatformFacade facade = new ShippingPlatformFacade();
        User customer = facade.login("customer@ship.com", "1234");
        System.out.println("Logged in as: " + customer);

        // 1. Eligible Return (SHP-2001, Delivered 2 days ago)
        System.out.println("\n--- [1] Submit Eligible Return (SHP-2001) ---");
        ReturnRequest ret = facade.submitReturnRequest("SHP-2001", ReturnReason.DEFECTIVE_PRODUCT, "Keyboard spacebar sticks intermittently.");
        System.out.println("Created Return: " + ret);

        // 2. Chain stops at ShipmentStatusHandler (SHP-2002 is IN_TRANSIT)
        System.out.println("\n--- [2] Reject Return for In-Transit Shipment (SHP-2002) ---");
        try {
            facade.submitReturnRequest("SHP-2002", ReturnReason.NO_LONGER_NEEDED, "Cancel please");
        } catch (IllegalArgumentException ex) {
            System.out.println("Blocked as expected -> " + ex.getMessage());
        }

        // 3. Chain stops at ReturnWindowHandler (SHP-2004 delivered 20 days ago > 14-day limit)
        System.out.println("\n--- [3] Reject Return Outside 14-Day Window (SHP-2004) ---");
        try {
            facade.submitReturnRequest("SHP-2004", ReturnReason.NO_LONGER_NEEDED, "Too late to return");
        } catch (IllegalArgumentException ex) {
            System.out.println("Blocked as expected -> " + ex.getMessage());
        }

        // 4. Submit Claim as Customer
        System.out.println("\n--- [4] Submit Late Delivery Claim (SHP-2002) ---");
        Claim lateClaim = facade.submitClaim("SHP-2002", ClaimType.LATE_DELIVERY, "Shipment stuck on customs/weather delay for >24h.");
        System.out.println("Created Claim: " + lateClaim);

        // 5. Switch to Admin to approve return (schedules reverse pickup!) & resolve claim
        System.out.println("\n--- [5] Admin Review, Reverse Pickup Scheduling, and Claim Resolution ---");
        facade.login("admin@ship.com", "1234");
        ReturnRequest approvedRet = facade.approveReturnRequest(ret.getReturnId(), "Approved; courier pickup assigned.");
        System.out.println("Approved Return: " + approvedRet + " | Reverse Pickup ID: " + approvedRet.getReturnPickupId());

        facade.completeReturnRequest(approvedRet.getReturnId(), "Parcel returned to warehouse");
        System.out.println("Original shipment status after return completion: " + facade.trackShipment("SHP-2001").getStatus());

        facade.markClaimUnderReview(lateClaim.getClaimId());
        Claim resolvedClaim = facade.approveClaim(lateClaim.getClaimId(), "Shipping fee refunded due to carrier delay.", 140.0);
        System.out.println("Resolved Claim: " + resolvedClaim + " | Compensation: " + resolvedClaim.getCompensationAmount() + " EGP");
    }
}
