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
 * Adapter translating FedEx's {@link FedExTrackingApi.FedExScanRecord} format
 * (alpha scan codes + hub codes + epoch millis) into unified {@link TrackingEvent}s.
 */
public class FedExTrackingAdapter implements TrackingProvider {
    private final FedExTrackingApi fedExApi;

    public FedExTrackingAdapter() {
        this(new FedExTrackingApi());
    }

    public FedExTrackingAdapter(FedExTrackingApi fedExApi) {
        this.fedExApi = fedExApi;
    }

    @Override
    public String getProviderName() {
        return "FedEx Tracking Adapter";
    }

    @Override
    public boolean supportsCourier(String courierName) {
        return courierName != null && courierName.toLowerCase().contains("fedex");
    }

    @Override
    public List<TrackingEvent> fetchTrackingUpdates(Shipment shipment) {
        List<FedExTrackingApi.FedExScanRecord> rawRecords = fedExApi.queryScans(shipment);
        List<TrackingEvent> events = new ArrayList<>();

        for (FedExTrackingApi.FedExScanRecord record : rawRecords) {
            LocalDateTime timestamp = Instant.ofEpochMilli(record.getEpochMillis())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            events.add(translateScan(shipment, record.getScanCode(), record.getHubCode(),
                    record.getScanMessage(), record.isExceptionFlag(), timestamp));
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
        boolean isException = "DE".equalsIgnoreCase(carrierStatusCode)
                || "DF".equalsIgnoreCase(carrierStatusCode)
                || "RS".equalsIgnoreCase(carrierStatusCode);
        return translateScan(shipment, carrierStatusCode, location, details, isException, timestamp);
    }

    private TrackingEvent translateScan(
            Shipment shipment,
            String scanCode,
            String hubCode,
            String scanMessage,
            boolean exceptionFlag,
            LocalDateTime timestamp
    ) {
        String code = (scanCode == null) ? "IT" : scanCode.trim().toUpperCase();
        ShipmentStatus mappedStatus = switch (code) {
            case "OC" -> ShipmentStatus.CREATED;
            case "PU" -> ShipmentStatus.PICKED_UP;
            case "IT", "DE" -> ShipmentStatus.IN_TRANSIT;
            case "OD" -> ShipmentStatus.OUT_FOR_DELIVERY;
            case "DL" -> ShipmentStatus.DELIVERED;
            case "DF" -> ShipmentStatus.DELIVERY_FAILED;
            case "RS" -> ShipmentStatus.RETURNED;
            default -> throw new IllegalArgumentException("Unknown FedEx scan code: " + code);
        };

        boolean isException = exceptionFlag || "DE".equals(code) || "DF".equals(code) || "RS".equals(code);
        String exceptionDetails = isException ? scanMessage : null;
        String readableLocation = "FedEx Hub [" + (hubCode != null ? hubCode : "CAI-HUB") + "]";

        return new TrackingEvent(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                mappedStatus,
                readableLocation,
                scanMessage,
                timestamp,
                isException,
                exceptionDetails,
                "FDX:" + code
        );
    }
}
