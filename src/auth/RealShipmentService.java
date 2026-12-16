package auth;

import dispatch.DispatchInvoker;

public class RealShipmentService implements ShipmentService {
    private final DispatchInvoker dispatchInvoker;

    public RealShipmentService() {
        this(new DispatchInvoker());
    }

    public RealShipmentService(DispatchInvoker dispatchInvoker) {
        this.dispatchInvoker = dispatchInvoker;
    }

    @Override
    public String bookShipment(String shipmentId) {
        return "Shipment " + shipmentId + " booked successfully.";
    }

    @Override
    public String confirmPickup(String pickupId, String actorName) {
        dispatchInvoker.confirmPickup(pickupId, actorName);
        return "Pickup " + pickupId + " confirmed successfully.";
    }

    @Override
    public String reschedulePickup(String pickupId, String newSlot, String actorName) {
        dispatchInvoker.reschedulePickup(pickupId, newSlot, actorName);
        return "Pickup " + pickupId + " rescheduled to " + newSlot + ".";
    }

    @Override
    public String cancelPickup(String shipmentId) {
        return "Pickup for shipment " + shipmentId + " has been canceled.";
    }

    @Override
    public String cancelPickup(String pickupId, String actorName) {
        dispatchInvoker.cancelPickup(pickupId, actorName);
        return "Pickup " + pickupId + " cancelled.";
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