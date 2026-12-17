package tracking.observer;

import auth.Role;
import auth.User;
import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete Observer that automatically generates customer-facing notifications whenever
 * an important shipment status transition or delivery exception occurs.
 */
public class CustomerNotificationService implements ShipmentObserver {
    private final List<CustomerNotification> notifications = new ArrayList<>();

    @Override
    public void onShipmentUpdated(ShipmentTrackingUpdate update) {
        if (update == null || update.getShipment() == null) {
            return;
        }
        Shipment shipment = update.getShipment();
        ShipmentStatus newStatus = update.getNewStatus();
        TrackingEvent event = update.getTrackingEvent();

        if (!isNotifiableEvent(update)) {
            return;
        }

        String recipientName = (shipment.getRecipientAddress() != null)
                ? shipment.getRecipientAddress().getContactName()
                : "Customer";
        String title = buildTitle(newStatus, update.isException());
        String detail = (event != null) ? event.getDescription() : newStatus.getDisplayName();
        String location = (event != null) ? " at " + event.getLocation() : "";
        String message = String.format("Shipment %s (%s via %s): %s%s.",
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                detail,
                location);

        notifications.add(new CustomerNotification(
                shipment.getCustomerId(),
                recipientName,
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                newStatus,
                title,
                message,
                update.isException(),
                update.getOccurredAt()
        ));
    }

    private boolean isNotifiableEvent(ShipmentTrackingUpdate update) {
        ShipmentStatus status = update.getNewStatus();
        if (update.isException()) {
            return true;
        }
        return status == ShipmentStatus.PICKED_UP
                || status == ShipmentStatus.IN_TRANSIT
                || status == ShipmentStatus.OUT_FOR_DELIVERY
                || status == ShipmentStatus.DELIVERED
                || status == ShipmentStatus.DELIVERY_FAILED
                || status == ShipmentStatus.RETURNED;
    }

    private String buildTitle(ShipmentStatus status, boolean exception) {
        if (exception && status == ShipmentStatus.IN_TRANSIT) {
            return "Shipment Delay Exception";
        }
        return switch (status) {
            case CREATED -> "Shipment Label Created";
            case PICKED_UP -> "Parcel Picked Up";
            case IN_TRANSIT -> "Shipment In Transit";
            case OUT_FOR_DELIVERY -> "Out for Delivery Today";
            case DELIVERED -> "Parcel Delivered";
            case DELIVERY_FAILED -> "Delivery Attempt Failed";
            case RETURNED -> "Shipment Returned to Sender";
        };
    }

    public List<CustomerNotification> getAllNotifications() {
        List<CustomerNotification> copy = new ArrayList<>(notifications);
        Collections.reverse(copy);
        return Collections.unmodifiableList(copy);
    }

    public List<CustomerNotification> getNotificationsForShipment(String shipmentId) {
        List<CustomerNotification> result = new ArrayList<>();
        for (CustomerNotification n : notifications) {
            if (n.getShipmentId().equalsIgnoreCase(shipmentId)) {
                result.add(n);
            }
        }
        Collections.reverse(result);
        return Collections.unmodifiableList(result);
    }

    public List<CustomerNotification> getNotificationsForUser(User user) {
        if (user == null) {
            return List.of();
        }
        if (user.getRole() != Role.CUSTOMER) {
            return getAllNotifications();
        }
        List<CustomerNotification> result = new ArrayList<>();
        for (CustomerNotification n : notifications) {
            boolean idMatches = n.getCustomerId() != null && n.getCustomerId().equalsIgnoreCase(user.getUserId());
            boolean nameMatches = n.getRecipientName() != null && n.getRecipientName().equalsIgnoreCase(user.getName());
            if (idMatches || nameMatches || n.getCustomerId() == null) {
                result.add(n);
            }
        }
        Collections.reverse(result);
        return Collections.unmodifiableList(result);
    }

    public void markAllReadForShipment(String shipmentId) {
        for (CustomerNotification n : notifications) {
            if (n.getShipmentId().equalsIgnoreCase(shipmentId)) {
                n.markAsRead();
            }
        }
    }
}
