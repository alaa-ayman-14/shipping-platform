package tracking.observer;

/**
 * Observer interface for reacting to {@link shipments.Shipment} status transitions and tracking exceptions.
 * Additional observers can be registered without modifying Shipment's core logic.
 */
public interface ShipmentObserver {
    void onShipmentUpdated(ShipmentTrackingUpdate update);
}
