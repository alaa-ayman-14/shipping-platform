package auth;

public class RealShipmentService implements ShipmentService {
    @Override
    public String bookShipment(String shipmentId) {
        return "Shipment " + shipmentId + " booked successfully.";
    }

    @Override
    public String cancelPickup(String shipmentId) {
        return "Pickup for shipment " + shipmentId + " has been canceled.";
    }

    @Override
    public String fileClaim(String shipmentId, String reason) {
        return "Claim filed for shipment " + shipmentId + " (Reason: " + reason + ").";
    }

    @Override
    public String updateCourierCatalog(String courierName, boolean active) {
        return "Courier " + courierName + " active status set to: " + active;
    }
}