package tracking.observer;

import shipments.ShipmentStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Notification record delivered to customers when important shipment events occur.
 */
public class CustomerNotification {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String notificationId;
    private final String customerId;
    private final String recipientName;
    private final String shipmentId;
    private final String trackingNumber;
    private final ShipmentStatus status;
    private final String title;
    private final String message;
    private final boolean exceptionAlert;
    private final LocalDateTime timestamp;
    private boolean read;

    public CustomerNotification(
            String customerId,
            String recipientName,
            String shipmentId,
            String trackingNumber,
            ShipmentStatus status,
            String title,
            String message,
            boolean exceptionAlert,
            LocalDateTime timestamp
    ) {
        this.notificationId = "NTF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.customerId = customerId;
        this.recipientName = recipientName;
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.status = status;
        this.title = title;
        this.message = message;
        this.exceptionAlert = exceptionAlert;
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.read = false;
    }

    public String getNotificationId() { return notificationId; }
    public String getCustomerId() { return customerId; }
    public String getRecipientName() { return recipientName; }
    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public ShipmentStatus getStatus() { return status; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isExceptionAlert() { return exceptionAlert; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public boolean isRead() { return read; }
    public void markAsRead() { this.read = true; }

    public String getFormattedTimestamp() {
        return timestamp.format(FMT);
    }

    @Override
    public String toString() {
        String tag = exceptionAlert ? "[ALERT] " : "";
        return String.format("[%s] %s%s (%s): %s",
                getFormattedTimestamp(), tag, title, shipmentId, message);
    }
}
