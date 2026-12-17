package tracking;

import shipments.ShipmentStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Unified internal tracking event model produced by {@link tracking.adapter.TrackingProvider}
 * adapters or internal shipment lifecycle transitions.
 */
public class TrackingEvent {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String eventId;
    private final String shipmentId;
    private final String trackingNumber;
    private final String courierName;
    private final ShipmentStatus status;
    private final String location;
    private final String description;
    private final LocalDateTime timestamp;
    private final boolean exceptionEvent;
    private final String exceptionDetails;
    private final String rawCarrierCode;

    public TrackingEvent(
            String shipmentId,
            String trackingNumber,
            String courierName,
            ShipmentStatus status,
            String location,
            String description,
            LocalDateTime timestamp,
            boolean exceptionEvent,
            String exceptionDetails,
            String rawCarrierCode
    ) {
        this.eventId = "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.courierName = courierName;
        this.status = status;
        this.location = (location == null || location.isBlank()) ? "Sorting Facility" : location.trim();
        this.description = (description == null || description.isBlank()) ? status.getDisplayName() : description.trim();
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.exceptionEvent = exceptionEvent || status == ShipmentStatus.DELIVERY_FAILED || status == ShipmentStatus.RETURNED;
        this.exceptionDetails = exceptionDetails;
        this.rawCarrierCode = (rawCarrierCode == null || rawCarrierCode.isBlank()) ? status.name() : rawCarrierCode;
    }

    public String getEventId() { return eventId; }
    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getCourierName() { return courierName; }
    public ShipmentStatus getStatus() { return status; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public boolean isExceptionEvent() { return exceptionEvent; }
    public String getExceptionDetails() { return exceptionDetails; }
    public String getRawCarrierCode() { return rawCarrierCode; }

    public String getFormattedTimestamp() {
        return timestamp.format(DISPLAY_FMT);
    }

    @Override
    public String toString() {
        String prefix = exceptionEvent ? "[EXCEPTION] " : "";
        return String.format("[%s] %s%s - %s (%s) [Code: %s]",
                getFormattedTimestamp(), prefix, status.getDisplayName(), description, location, rawCarrierCode);
    }
}
