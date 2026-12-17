package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter translating Aramex numeric status rows (100..700 + {@code dd/MM/yyyy HH:mm} dates)
 * into unified {@link TrackingEvent}s.
 */
public class AramexTrackingAdapter implements TrackingProvider {
    private final AramexTrackingClient aramexClient;

    public AramexTrackingAdapter() {
        this(new AramexTrackingClient());
    }

    public AramexTrackingAdapter(AramexTrackingClient aramexClient) {
        this.aramexClient = aramexClient;
    }

    @Override
    public String getProviderName() {
        return "Aramex Tracking Adapter";
    }

    @Override
    public boolean supportsCourier(String courierName) {
        return courierName != null && courierName.toLowerCase().contains("aramex");
    }

    @Override
    public List<TrackingEvent> fetchTrackingUpdates(Shipment shipment) {
        List<AramexTrackingClient.AramexTrackingRow> rows = aramexClient.getWaybillHistory(shipment);
        List<TrackingEvent> events = new ArrayList<>();
        for (AramexTrackingClient.AramexTrackingRow row : rows) {
            LocalDateTime ts = LocalDateTime.parse(row.getActionDateStr(), AramexTrackingClient.ARAMEX_DATE_FMT);
            events.add(translateCode(shipment, row.getStatusCode(), row.getFacilityCity(), row.getUpdateRemarks(), ts));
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
        int code;
        try {
            code = Integer.parseInt(carrierStatusCode.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Aramex adapter expects numeric status codes (100-700), got: " + carrierStatusCode);
        }
        return translateCode(shipment, code, location, details, timestamp);
    }

    private TrackingEvent translateCode(
            Shipment shipment,
            int code,
            String facilityCity,
            String remarks,
            LocalDateTime timestamp
    ) {
        ShipmentStatus mappedStatus = switch (code) {
            case 100 -> ShipmentStatus.CREATED;
            case 200 -> ShipmentStatus.PICKED_UP;
            case 300, 602 -> ShipmentStatus.IN_TRANSIT;
            case 400 -> ShipmentStatus.OUT_FOR_DELIVERY;
            case 500 -> ShipmentStatus.DELIVERED;
            case 601 -> ShipmentStatus.DELIVERY_FAILED;
            case 700 -> ShipmentStatus.RETURNED;
            default -> throw new IllegalArgumentException("Unknown Aramex numeric status code: " + code);
        };

        boolean isException = (code == 601 || code == 602 || code == 700);
        String exceptionDetails = isException ? remarks : null;

        return new TrackingEvent(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                mappedStatus,
                "Aramex Station - " + (facilityCity != null ? facilityCity : "Cairo"),
                remarks,
                timestamp,
                isException,
                exceptionDetails,
                "ARX:" + code
        );
    }
}
