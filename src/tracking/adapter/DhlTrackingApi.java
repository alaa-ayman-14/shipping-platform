package tracking.adapter;

import shipments.Shipment;
import shipments.ShipmentStatus;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Simulated external DHL Express API (Adaptee) returning pipe-delimited checkpoint strings
 * in the format: {@code ISO_UTC_TIMESTAMP|EVENT_CODE|FACILITY|DESCRIPTION|DELAY_REASON}.
 */
public class DhlTrackingApi {
    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_INSTANT;

    public List<String> fetchCheckpointStrings(Shipment shipment) {
        List<String> lines = new ArrayList<>();
        LocalDateTime base = shipment.getCreatedAt();
        String originCity = shipment.getSenderAddress().getCity().toUpperCase();
        String destCity = shipment.getRecipientAddress().getCity().toUpperCase();

        lines.add(formatLine(base, "SHP_INFO", originCity + "_GATEWAY",
                "DHL electronic shipment data received", ""));

        ShipmentStatus status = shipment.getStatus();
        if (status == ShipmentStatus.CREATED) {
            lines.add(formatLine(LocalDateTime.now(), "PU_DONE", originCity + "_GATEWAY",
                    "Shipment picked up by DHL Express driver", ""));
            return lines;
        }

        lines.add(formatLine(base.plusHours(2), "PU_DONE", originCity + "_GATEWAY",
                "Shipment picked up by DHL Express driver", ""));
        if (status == ShipmentStatus.PICKED_UP) {
            return lines;
        }

        lines.add(formatLine(base.plusHours(7), "PL_TRANSIT", "CAIRO_AIR_HUB",
                "Processed at DHL Express Cairo hub", ""));
        if (status == ShipmentStatus.IN_TRANSIT) {
            lines.add(formatLine(base.plusHours(12), "OH_HOLD", "CAIRO_AIR_HUB",
                    "Shipment delayed in transit due to customs/weather clearance",
                    "Weather & customs hold (+24h delay)"));
            return lines;
        }

        if (status == ShipmentStatus.DELIVERY_FAILED) {
            lines.add(formatLine(base.plusHours(16), "WC_DELIVERY", destCity + "_COURIER",
                    "With DHL delivery courier", ""));
            lines.add(formatLine(base.plusHours(20), "FD_ATTEMPT", destCity + "_COURIER",
                    "Delivery attempted - premises closed",
                    "Recipient premises closed"));
            return lines;
        }

        lines.add(formatLine(base.plusHours(16), "WC_DELIVERY", destCity + "_COURIER",
                "With DHL delivery courier", ""));
        if (status == ShipmentStatus.OUT_FOR_DELIVERY) {
            return lines;
        }

        lines.add(formatLine(base.plusHours(22), "OK_POD", destCity + "_DELIVERY",
                "Delivered with Proof of Delivery", ""));

        if (status == ShipmentStatus.RETURNED) {
            lines.add(formatLine(base.plusHours(48), "RT_SENDER", originCity + "_GATEWAY",
                    "Returned to shipper facility", "Return completed"));
        }
        return lines;
    }

    private String formatLine(LocalDateTime time, String code, String area, String desc, String delay) {
        String iso = ISO_UTC.format(time.toInstant(ZoneOffset.UTC));
        return String.join("|", iso, code, area, desc, delay);
    }
}
