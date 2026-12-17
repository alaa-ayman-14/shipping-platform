package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Simulated external FedEx API (Adaptee) returning proprietary scan records
 * with short alpha scan codes, hub codes, and Unix epoch millisecond timestamps.
 */
public class FedExTrackingApi {

    public static class FedExScanRecord {
        private final String airwayBill;
        private final String scanCode;
        private final String hubCode;
        private final long epochMillis;
        private final boolean exceptionFlag;
        private final String scanMessage;

        public FedExScanRecord(
                String airwayBill,
                String scanCode,
                String hubCode,
                long epochMillis,
                boolean exceptionFlag,
                String scanMessage
        ) {
            this.airwayBill = airwayBill;
            this.scanCode = scanCode;
            this.hubCode = hubCode;
            this.epochMillis = epochMillis;
            this.exceptionFlag = exceptionFlag;
            this.scanMessage = scanMessage;
        }

        public String getAirwayBill() { return airwayBill; }
        public String getScanCode() { return scanCode; }
        public String getHubCode() { return hubCode; }
        public long getEpochMillis() { return epochMillis; }
        public boolean isExceptionFlag() { return exceptionFlag; }
        public String getScanMessage() { return scanMessage; }
    }

    public List<FedExScanRecord> queryScans(Shipment shipment) {
        List<FedExScanRecord> records = new ArrayList<>();
        String awb = shipment.getTrackingNumber();
        String originHub = toHubCode(shipment.getSenderAddress().getCity());
        String destHub = toHubCode(shipment.getRecipientAddress().getCity());

        long baseMillis = shipment.getCreatedAt()
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
        long hour = 3_600_000L;

        records.add(new FedExScanRecord(awb, "OC", originHub, baseMillis, false,
                "Shipment information sent to FedEx"));

        ShipmentStatus status = shipment.getStatus();
        if (status == ShipmentStatus.CREATED) {
            // Simulate next realistic scan available from carrier feed
            records.add(new FedExScanRecord(awb, "PU", originHub,
                    Math.max(baseMillis + hour, Instant.now().toEpochMilli()),
                    false, "Picked up by FedEx courier"));
            return records;
        }

        records.add(new FedExScanRecord(awb, "PU", originHub, baseMillis + 2 * hour, false,
                "Picked up by FedEx courier"));
        if (status == ShipmentStatus.PICKED_UP) {
            return records;
        }

        records.add(new FedExScanRecord(awb, "IT", "CAI-SORT-01", baseMillis + 8 * hour, false,
                "In transit at FedEx regional sort facility"));
        if (status == ShipmentStatus.IN_TRANSIT) {
            return records;
        }

        if (status == ShipmentStatus.DELIVERY_FAILED) {
            records.add(new FedExScanRecord(awb, "OD", destHub, baseMillis + 18 * hour, false,
                    "On FedEx vehicle for delivery"));
            records.add(new FedExScanRecord(awb, "DF", destHub, baseMillis + 22 * hour, true,
                    "Delivery exception: Customer not available at address"));
            return records;
        }

        records.add(new FedExScanRecord(awb, "OD", destHub, baseMillis + 18 * hour, false,
                "On FedEx vehicle for delivery"));
        if (status == ShipmentStatus.OUT_FOR_DELIVERY) {
            return records;
        }

        records.add(new FedExScanRecord(awb, "DL", destHub, baseMillis + 24 * hour, false,
                "Delivered - Signed for by " + shipment.getRecipientAddress().getContactName()));

        if (status == ShipmentStatus.RETURNED) {
            records.add(new FedExScanRecord(awb, "RS", originHub, baseMillis + 48 * hour, true,
                    "Returned to shipper per approved return authorization"));
        }
        return records;
    }

    private String toHubCode(String city) {
        if (city == null || city.isBlank()) return "EGY-HUB";
        String clean = city.trim().toUpperCase();
        return (clean.length() >= 3 ? clean.substring(0, 3) : clean) + "-HUB";
    }
}
