package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Simulated external Aramex client (Adaptee) using numeric status codes (100..700)
 * and {@code dd/MM/yyyy HH:mm} timestamp strings.
 */
public class AramexTrackingClient {
    public static final DateTimeFormatter ARAMEX_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static class AramexTrackingRow {
        private final int statusCode;
        private final String actionDateStr;
        private final String facilityCity;
        private final String updateRemarks;

        public AramexTrackingRow(int statusCode, String actionDateStr, String facilityCity, String updateRemarks) {
            this.statusCode = statusCode;
            this.actionDateStr = actionDateStr;
            this.facilityCity = facilityCity;
            this.updateRemarks = updateRemarks;
        }

        public int getStatusCode() { return statusCode; }
        public String getActionDateStr() { return actionDateStr; }
        public String getFacilityCity() { return facilityCity; }
        public String getUpdateRemarks() { return updateRemarks; }
    }

    public List<AramexTrackingRow> getWaybillHistory(Shipment shipment) {
        List<AramexTrackingRow> rows = new ArrayList<>();
        LocalDateTime base = shipment.getCreatedAt();
        String origin = shipment.getSenderAddress().getCity();
        String dest = shipment.getRecipientAddress().getCity();

        rows.add(new AramexTrackingRow(100, base.format(ARAMEX_DATE_FMT), origin,
                "Aramex electronic waybill created"));

        ShipmentStatus status = shipment.getStatus();
        if (status == ShipmentStatus.CREATED) {
            rows.add(new AramexTrackingRow(200, LocalDateTime.now().format(ARAMEX_DATE_FMT), origin,
                    "Collected from shipper by Aramex courier"));
            return rows;
        }

        rows.add(new AramexTrackingRow(200, base.plusHours(3).format(ARAMEX_DATE_FMT), origin,
                "Collected from shipper by Aramex courier"));
        if (status == ShipmentStatus.PICKED_UP) {
            return rows;
        }

        rows.add(new AramexTrackingRow(300, base.plusHours(9).format(ARAMEX_DATE_FMT), "Cairo Operations Hub",
                "Departed Aramex sorting center"));
        if (status == ShipmentStatus.IN_TRANSIT) {
            return rows;
        }

        rows.add(new AramexTrackingRow(400, base.plusHours(17).format(ARAMEX_DATE_FMT), dest,
                "Out for delivery with Aramex courier"));
        if (status == ShipmentStatus.OUT_FOR_DELIVERY) {
            return rows;
        }

        if (status == ShipmentStatus.DELIVERY_FAILED) {
            rows.add(new AramexTrackingRow(601, base.plusHours(21).format(ARAMEX_DATE_FMT), dest,
                    "Delivery attempt unsuccessful - customer unreachable by phone"));
            return rows;
        }

        rows.add(new AramexTrackingRow(500, base.plusHours(22).format(ARAMEX_DATE_FMT), dest,
                "Delivered to recipient"));
        if (status == ShipmentStatus.RETURNED) {
            rows.add(new AramexTrackingRow(700, base.plusHours(48).format(ARAMEX_DATE_FMT), origin,
                    "Returned to origin shipper"));
        }
        return rows;
    }
}
