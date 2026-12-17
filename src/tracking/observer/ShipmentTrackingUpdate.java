package tracking.observer;

import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

import java.time.LocalDateTime;

/**
 * Event payload emitted to {@link ShipmentObserver} instances whenever a shipment's state changes
 * or a delivery exception occurs.
 */
public class ShipmentTrackingUpdate {
    private final Shipment shipment;
    private final ShipmentStatus previousStatus;
    private final ShipmentStatus newStatus;
    private final TrackingEvent trackingEvent;
    private final LocalDateTime occurredAt;

    public ShipmentTrackingUpdate(
            Shipment shipment,
            ShipmentStatus previousStatus,
            ShipmentStatus newStatus,
            TrackingEvent trackingEvent
    ) {
        this.shipment = shipment;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.trackingEvent = trackingEvent;
        this.occurredAt = (trackingEvent != null) ? trackingEvent.getTimestamp() : LocalDateTime.now();
    }

    public Shipment getShipment() { return shipment; }
    public ShipmentStatus getPreviousStatus() { return previousStatus; }
    public ShipmentStatus getNewStatus() { return newStatus; }
    public TrackingEvent getTrackingEvent() { return trackingEvent; }
    public LocalDateTime getOccurredAt() { return occurredAt; }

    public boolean isException() {
        return newStatus == ShipmentStatus.DELIVERY_FAILED
                || newStatus == ShipmentStatus.RETURNED
                || (trackingEvent != null && trackingEvent.isExceptionEvent());
    }
}
