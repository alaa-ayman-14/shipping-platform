package tracking.adapter;

import shipments.Shipment;
import tracking.TrackingEvent;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Target interface in the Adapter pattern for tracking providers.
 * {@link tracking.TrackingService} interacts strictly with this common interface,
 * remaining decoupled from courier-specific payload formats.
 */
public interface TrackingProvider {
    String getProviderName();

    boolean supportsCourier(String courierName);

    /**
     * Fetches and adapts carrier-native tracking updates for the given shipment
     * into unified {@link TrackingEvent} instances.
     */
    List<TrackingEvent> fetchTrackingUpdates(Shipment shipment);

    /**
     * Adapts a single carrier-specific status code/update into a unified {@link TrackingEvent}.
     */
    TrackingEvent adaptCarrierUpdate(
            Shipment shipment,
            String carrierStatusCode,
            String location,
            String details,
            LocalDateTime timestamp
    );
}
