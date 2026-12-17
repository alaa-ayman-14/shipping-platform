package returns;

public enum ReturnReason {
    DAMAGED_IN_TRANSIT("Damaged in Transit"),
    WRONG_ITEM_DELIVERED("Wrong Item Delivered"),
    DEFECTIVE_PRODUCT("Defective / Not Working"),
    MISSING_PARTS("Missing Parts / Incomplete"),
    NO_LONGER_NEEDED("No Longer Needed");

    private final String displayName;

    ReturnReason(String displayName) {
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
