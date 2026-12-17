package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter translating DHL Express pipe-delimited ISO-8601 checkpoint strings into unified {@link TrackingEvent}s.
 */
public class DhlTrackingAdapter implements TrackingProvider {
    private final DhlTrackingApi dhlApi;

    public DhlTrackingAdapter() {
        this(new DhlTrackingApi());
    }

    public DhlTrackingAdapter(DhlTrackingApi dhlApi) {
        this.dhlApi = dhlApi;
    }

    @Override
    public String getProviderName() {
        return "DHL Express Tracking Adapter";
    }

    @Override
    public boolean supportsCourier(String courierName) {
        return courierName != null && courierName.toLowerCase().contains("dhl");
    }

    @Override
    public List<TrackingEvent> fetchTrackingUpdates(Shipment shipment) {
        List<String> rawLines = dhlApi.fetchCheckpointStrings(shipment);
        List<TrackingEvent> events = new ArrayList<>();
        for (String line : rawLines) {
            events.add(parseCheckpointLine(shipment, line));
        }
        return events;
    }

    @Override
    public TrackingEvent adaptCarrierUpdate(
            Shipment shipment,
            String carrierStatusCode,
            String location,
            String details,
            LocalDateTime timestamp
    ) {
        return buildEvent(shipment, carrierStatusCode, location, details, null, timestamp);
    }

    private TrackingEvent parseCheckpointLine(Shipment shipment, String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 4) {
            throw new IllegalArgumentException("Malformed DHL checkpoint payload: " + line);
        }
        LocalDateTime timestamp = Instant.parse(parts[0].trim())
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        String eventCode = parts[1].trim();
        String serviceArea = parts[2].trim();
        String description = parts[3].trim();
        String delayReason = (parts.length >= 5 && !parts[4].isBlank()) ? parts[4].trim() : null;

        return buildEvent(shipment, eventCode, serviceArea, description, delayReason, timestamp);
    }

    private TrackingEvent buildEvent(
            Shipment shipment,
            String eventCode,
            String serviceArea,
            String description,
            String delayReason,
            LocalDateTime timestamp
    ) {
        String code = (eventCode == null) ? "PL_TRANSIT" : eventCode.trim().toUpperCase();
        ShipmentStatus mappedStatus = switch (code) {
            case "SHP_INFO" -> ShipmentStatus.CREATED;
            case "PU_DONE" -> ShipmentStatus.PICKED_UP;
            case "PL_TRANSIT", "OH_HOLD" -> ShipmentStatus.IN_TRANSIT;
            case "WC_DELIVERY" -> ShipmentStatus.OUT_FOR_DELIVERY;
            case "OK_POD" -> ShipmentStatus.DELIVERED;
            case "FD_ATTEMPT" -> ShipmentStatus.DELIVERY_FAILED;
            case "RT_SENDER" -> ShipmentStatus.RETURNED;
            default -> throw new IllegalArgumentException("Unknown DHL event code: " + code);
        };

        boolean isException = "OH_HOLD".equals(code) || "FD_ATTEMPT".equals(code) || "RT_SENDER".equals(code)
                || (delayReason != null && !delayReason.isBlank());
        String exceptionDetails = (delayReason != null && !delayReason.isBlank())
                ? delayReason
                : (isException ? description : null);

        return new TrackingEvent(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                mappedStatus,
                "DHL Facility (" + (serviceArea != null ? serviceArea : "CAIRO_GATEWAY") + ")",
                description,
                timestamp,
                isException,
                exceptionDetails,
                "DHL:" + code
        );
    }
}
