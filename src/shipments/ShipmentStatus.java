package shipments;

/**
 * Represents the lifecycle stages of a {@link Shipment}.
 */
public enum ShipmentStatus {
    CREATED("Created"),
    PICKED_UP("Picked Up"),
    IN_TRANSIT("In Transit"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    DELIVERY_FAILED("Delivery Failed"),
    RETURNED("Returned");

    private final String displayName;

    ShipmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
