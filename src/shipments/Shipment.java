package shipments;

import auth.Address;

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
    }

    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public Address getSenderAddress() { return senderAddress; }
    public Address getRecipientAddress() { return recipientAddress; }
    public ShipmentComponent getCargo() { return cargo; }
    public String getCourierName() { return courierName; }
    public String getServiceTier() { return serviceTier; }
    public double getEstimatedCost() { return estimatedCost; }
    public String getPickupSlot() { return pickupSlot; }
    public boolean isInsured() { return insured; }
    public boolean isFragile() { return fragile; }
    public boolean isCashOnDelivery() { return cashOnDelivery; }

    public double getTotalWeightKg() {
        return cargo.getWeightKg();
    }

    public String generateShippingLabel() {
        StringBuilder addons = new StringBuilder();
        if (insured) addons.append("[INSURED] ");
        if (fragile) addons.append("[FRAGILE] ");
        if (cashOnDelivery) addons.append("[COD] ");
        if (addons.length() == 0) addons.append("NONE");

        return "==================================================\n"
             + "           CARTAGE OFFICIAL SHIPPING LABEL        \n"
             + "==================================================\n"
             + "Shipment ID  : " + shipmentId + "\n"
             + "Tracking No. : " + trackingNumber + "\n"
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
        return String.format("%s | %s (%s) | %.2f kg | %.2f EGP | Track: %s",
                shipmentId, courierName, serviceTier, getTotalWeightKg(), estimatedCost, trackingNumber);
    }
}