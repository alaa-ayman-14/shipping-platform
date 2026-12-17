package returns;

public enum ClaimType {
    DAMAGED_PARCEL("Damaged Parcel"),
    LOST_SHIPMENT("Lost Shipment"),
    LATE_DELIVERY("Late Delivery");

    private final String displayName;

    ClaimType(String displayName) {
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
