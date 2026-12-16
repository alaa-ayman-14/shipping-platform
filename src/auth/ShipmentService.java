package auth;

public interface ShipmentService {
    String bookShipment(String shipmentId);
    String cancelPickup(String shipmentId);
    String fileClaim(String shipmentId, String reason);
    String updateCourierCatalog(String courierName, boolean active);

    String confirmPickup(String pickupId, String actorName);
    String reschedulePickup(String pickupId, String newSlot, String actorName);
    String cancelPickup(String pickupId, String actorName);

}