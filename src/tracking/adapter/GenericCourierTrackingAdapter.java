package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Fallback {@link TrackingProvider} adapter for newly added or custom couriers
 * created via Courier Management (e.g., Test Courier, Bosta).
 */
public class GenericCourierTrackingAdapter implements TrackingProvider {

    @Override
    public String getProviderName() {
        return "Generic Courier Tracking Adapter";
    }

    @Override
    public boolean supportsCourier(String courierName) {
        return courierName != null && !courierName.isBlank();
    }

    @Override
    public List<TrackingEvent> fetchTrackingUpdates(Shipment shipment) {
        ShipmentStatus nextStatus = switch (shipment.getStatus()) {
            case CREATED -> ShipmentStatus.PICKED_UP;
            case PICKED_UP -> ShipmentStatus.IN_TRANSIT;
            case IN_TRANSIT -> ShipmentStatus.OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> ShipmentStatus.DELIVERED;
            case DELIVERY_FAILED -> ShipmentStatus.OUT_FOR_DELIVERY;
            case DELIVERED, RETURNED -> shipment.getStatus();
        };

        return List.of(adaptCarrierUpdate(
                shipment,
                nextStatus.name(),
                shipment.getRecipientAddress().getCity(),
                "Carrier sync update: " + nextStatus.getDisplayName(),
                LocalDateTime.now()
        ));
    }

    @Override
    public TrackingEvent adaptCarrierUpdate(
            Shipment shipment,
            String carrierStatusCode,
            String location,
            String details,
            LocalDateTime timestamp
    ) {
        ShipmentStatus status = ShipmentStatus.valueOf(carrierStatusCode.trim().toUpperCase());
        boolean isException = status == ShipmentStatus.DELIVERY_FAILED || status == ShipmentStatus.RETURNED;
        return new TrackingEvent(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                status,
                location,
                details,
                timestamp,
                isException,
                isException ? details : null,
                "GEN:" + status.name()
        );
    }
}
