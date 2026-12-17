package returns;

public enum ReturnStatus {
    REQUESTED("Requested"),
    APPROVED("Approved"),
    PICKUP_SCHEDULED("Pickup Scheduled"),
    REJECTED("Rejected"),
    COMPLETED("Completed");

    private final String displayName;

    ReturnStatus(String displayName) {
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
