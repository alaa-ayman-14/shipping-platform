package shipments;

import auth.Address;
import java.time.LocalDateTime;
import java.util.UUID;

public class ShipmentBuilder {
    String shipmentId;
    String trackingNumber;
    Address senderAddress;
    Address recipientAddress;
    ShipmentComponent cargo;
    String courierName = "Bosta";
    String serviceTier = "Standard";
    double estimatedCost;
    String pickupSlot = "2026-12-20 11:00";
    boolean insured = false;
    boolean fragile = false;
    boolean cashOnDelivery = false;
    String customerId;
    String merchantId;
    LocalDateTime createdAt;

    public ShipmentBuilder() {
        this.shipmentId = "SHP-" + (1000 + (int) (Math.random() * 9000));
    }

    public ShipmentBuilder withShipmentId(String shipmentId) {
        this.shipmentId = shipmentId;
        return this;
    }

    public ShipmentBuilder withTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
        return this;
    }

    public ShipmentBuilder fromSender(Address senderAddress) {
        this.senderAddress = senderAddress;
        return this;
    }

    public ShipmentBuilder toRecipient(Address recipientAddress) {
        this.recipientAddress = recipientAddress;
        return this;
    }

    public ShipmentBuilder withCargo(ShipmentComponent cargo) {
        this.cargo = cargo;
        return this;
    }

    public ShipmentBuilder withEstimatedCost(double estimatedCost) {
        if (estimatedCost < 0) {
            throw new IllegalArgumentException("Estimated cost cannot be negative.");
        }

        this.estimatedCost = estimatedCost;
        return this;
    }

    public ShipmentBuilder viaCourier(String courierName, String serviceTier) {
        this.courierName = courierName;
        this.serviceTier = serviceTier;
        return this;
    }

    public ShipmentBuilder atPickupSlot(String pickupSlot) {
        this.pickupSlot = pickupSlot;
        return this;
    }

    public ShipmentBuilder withInsurance(boolean insured) {
        this.insured = insured;
        return this;
    }

    public ShipmentBuilder withFragileHandling(boolean fragile) {
        this.fragile = fragile;
        return this;
    }

    public ShipmentBuilder withCashOnDelivery(boolean cod) {
        this.cashOnDelivery = cod;
        return this;
    }

    public ShipmentBuilder forCustomer(String customerId) {
        this.customerId = customerId;
        return this;
    }

    public ShipmentBuilder forMerchant(String merchantId) {
        this.merchantId = merchantId;
        return this;
    }

    public ShipmentBuilder createdAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    public Shipment build() {
        if (senderAddress == null) {
            throw new IllegalStateException("Sender address is required to build a shipment.");
        }
        if (recipientAddress == null) {
            throw new IllegalStateException("Recipient address is required to build a shipment.");
        }
        if (senderAddress.getAddressId().equals(recipientAddress.getAddressId())) {
            throw new IllegalStateException("Sender and recipient addresses cannot be the same.");
        }
        if (cargo == null || cargo.getItemCount() == 0 || cargo.getWeightKg() <= 0) {
            throw new IllegalStateException("Shipment must contain at least one valid parcel.");
        }
        if (pickupSlot == null || !pickupSlot.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
            throw new IllegalStateException("Pickup slot must follow format YYYY-MM-DD HH:mm.");
        }

        if (this.trackingNumber == null || this.trackingNumber.isBlank()) {
            String prefix = courierName.length() >= 3
                    ? courierName.substring(0, 3).toUpperCase()
                    : "TRK";
            this.trackingNumber = prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }

        return new Shipment(this);
    }
}
