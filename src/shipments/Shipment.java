package shipments;

import auth.Address;
import shipments.state.CreatedState;
import shipments.state.ShipmentState;
import tracking.TrackingEvent;
import tracking.observer.ShipmentObserver;
import tracking.observer.ShipmentTrackingUpdate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class Shipment {
    private final String shipmentId;
    private final String trackingNumber;
    private final Address senderAddress;
    private final Address recipientAddress;
    private final ShipmentComponent cargo;
    private final String courierName;
    private final String serviceTier;
    private final double estimatedCost;
    private final String pickupSlot;
    private final boolean insured;
    private final boolean fragile;
    private final boolean cashOnDelivery;
    private final String customerId;
    private final String merchantId;
    private final LocalDateTime createdAt;

    private ShipmentState currentState;
    private LocalDateTime deliveredAt;
    private final List<ShipmentObserver> observers = new ArrayList<>();

    Shipment(ShipmentBuilder builder) {
        this.shipmentId = builder.shipmentId;
        this.trackingNumber = builder.trackingNumber;
        this.senderAddress = builder.senderAddress;
        this.recipientAddress = builder.recipientAddress;
        this.cargo = builder.cargo;
        this.courierName = builder.courierName;
        this.serviceTier = builder.serviceTier;
        this.estimatedCost = builder.estimatedCost;
        this.pickupSlot = builder.pickupSlot;
        this.insured = builder.insured;
        this.fragile = builder.fragile;
        this.cashOnDelivery = builder.cashOnDelivery;
        this.customerId = builder.customerId;
        this.merchantId = builder.merchantId;
        this.createdAt = (builder.createdAt != null) ? builder.createdAt : LocalDateTime.now();
        this.currentState = new CreatedState();
    }

    public String getShipmentId() {
        return shipmentId;
    }
    public String getCustomerId() { return customerId; }
    public String getMerchantId() { return merchantId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }

    public ShipmentStatus getStatus() {
        return currentState.getStatus();
    }

    public ShipmentState getState() {
        return currentState;
    }

    public Set<ShipmentStatus> getAllowedNextStatuses() {
        return currentState.getAllowedTransitions();
    }

    public void markDeliveredTimestamp() {
        if (this.deliveredAt == null) {
            this.deliveredAt = LocalDateTime.now();
        }
    }

    public void addObserver(ShipmentObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(ShipmentObserver observer) {
        observers.remove(observer);
    }

    public List<ShipmentObserver> getObservers() {
        return Collections.unmodifiableList(observers);
    }

    public TrackingEvent transitionTo(ShipmentStatus targetStatus) {
        TrackingEvent event = new TrackingEvent(
                shipmentId,
                trackingNumber,
                courierName,
                targetStatus,
                (recipientAddress != null) ? recipientAddress.getCity() : "Cairo",
                "Shipment status updated to " + targetStatus.getDisplayName(),
                LocalDateTime.now(),
                targetStatus == ShipmentStatus.DELIVERY_FAILED || targetStatus == ShipmentStatus.RETURNED,
                null,
                targetStatus.name()
        );
        transitionTo(targetStatus, event);
        return event;
    }

    /**
     * Transitions the shipment through the State pattern and notifies all registered observers
     * whenever the status changes or a tracking exception occurs.
     */
    public void transitionTo(ShipmentStatus targetStatus, TrackingEvent triggerEvent) {
        ShipmentStatus previousStatus = currentState.getStatus();
        ShipmentState nextState = currentState.transitionTo(this, targetStatus);
        this.currentState = nextState;

        if (nextState.getStatus() == ShipmentStatus.DELIVERED && triggerEvent != null) {
            this.deliveredAt = triggerEvent.getTimestamp();
        }

        boolean isException = triggerEvent != null && triggerEvent.isExceptionEvent();
        if (nextState.getStatus() != previousStatus || isException) {
            notifyObservers(new ShipmentTrackingUpdate(this, previousStatus, nextState.getStatus(), triggerEvent));
        }
    }

    private void notifyObservers(ShipmentTrackingUpdate update) {
        for (ShipmentObserver observer : new ArrayList<>(observers)) {
            observer.onShipmentUpdated(update);
        }
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public Address getSenderAddress() {
        return senderAddress;
    }

    public Address getRecipientAddress() {
        return recipientAddress;
    }

    public ShipmentComponent getCargo() {
        return cargo;
    }

    public String getCourierName() {
        return courierName;
    }

    public String getServiceTier() {
        return serviceTier;
    }

    public double getEstimatedCost() {
        return estimatedCost;
    }

    public String getPickupSlot() {
        return pickupSlot;
    }

    public boolean isInsured() {
        return insured;
    }

    public boolean isFragile() {
        return fragile;
    }

    public boolean isCashOnDelivery() {
        return cashOnDelivery;
    }

    public double getTotalWeightKg() {
        return cargo.getWeightKg();
    }

    public String generateShippingLabel() {
        StringBuilder addons = new StringBuilder();
        if (insured)
            addons.append("[INSURED] ");
        if (fragile)
            addons.append("[FRAGILE] ");
        if (cashOnDelivery)
            addons.append("[COD] ");
        if (addons.length() == 0)
            addons.append("NONE");

        return "==================================================\n"
             + "           CARTAGE OFFICIAL SHIPPING LABEL        \n"
             + "==================================================\n"
             + "Shipment ID  : " + shipmentId + "\n"
             + "Tracking No. : " + trackingNumber + "\n"
             + "Status       : " + getStatus().getDisplayName() + "\n"
             + "Courier      : " + courierName + " (" + serviceTier + ")\n"
             + "Pickup Slot  : " + pickupSlot + "\n"
             + "--------------------------------------------------\n"
             + "FROM (Sender): " + senderAddress.getLabel() + " - " + senderAddress.getStreet() + ", " + senderAddress.getCity() + "\n"
             + "TO (Receiver): " + recipientAddress.getLabel() + " - " + recipientAddress.getStreet() + ", " + recipientAddress.getCity() + "\n"
             + "--------------------------------------------------\n"
             + "CARGO DETAILS:\n" + cargo.getSummary("  ") + "\n"
             + "--------------------------------------------------\n"
             + String.format("Total Weight : %.2f kg | Total Volume: %.0f cm3\n", cargo.getWeightKg(), cargo.getVolumeCm3())
             + "Add-Ons      : " + addons.toString().trim() + "\n"
             + String.format("Total Fee    : %.2f EGP\n", estimatedCost)
             + "==================================================";
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s) | %s | %.2f kg | Track: %s",
                shipmentId, courierName, serviceTier, getStatus().getDisplayName(), getTotalWeightKg(), trackingNumber);
    }
}