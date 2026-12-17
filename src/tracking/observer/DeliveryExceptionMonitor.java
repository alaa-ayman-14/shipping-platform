package tracking.observer;

import tracking.TrackingEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Additional concrete Observer capturing delivery exceptions (delays, failed deliveries,
 * and returns) independently of {@link CustomerNotificationService}, demonstrating Observer
 * extensibility without modifying {@link shipments.Shipment}.
 */
public class DeliveryExceptionMonitor implements ShipmentObserver {
    private final List<TrackingEvent> exceptionEvents = new ArrayList<>();

    @Override
    public void onShipmentUpdated(ShipmentTrackingUpdate update) {
        if (update != null && update.isException() && update.getTrackingEvent() != null) {
            exceptionEvents.add(update.getTrackingEvent());
        }
    }

    public List<TrackingEvent> getExceptionEvents() {
        return Collections.unmodifiableList(exceptionEvents);
    }

    public List<TrackingEvent> getExceptionsForShipment(String shipmentId) {
        List<TrackingEvent> matches = new ArrayList<>();
        for (TrackingEvent event : exceptionEvents) {
            if (event.getShipmentId().equalsIgnoreCase(shipmentId)) {
                matches.add(event);
            }
        }
        return Collections.unmodifiableList(matches);
    }
}
