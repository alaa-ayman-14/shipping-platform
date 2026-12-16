package dispatch;

import auth.Address;

import java.io.Serial;
import java.io.Serializable;

public class PickupRequest implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;  //to save data in a file later

    private final String pickupId;
    private final String shipmentId;
    private Address originAddress;
    private double totalWeightKg;
    private String scheduledSlot; // Expected format: "YYYY-MM-DD HH:mm"
    private PickupStatus status;

    public PickupRequest(String pickupId, String shipmentId, Address originAddress,
                         double totalWeightKg, String scheduledSlot) {
        this.pickupId = pickupId;
        this.shipmentId = shipmentId;
        this.originAddress = originAddress;
        this.totalWeightKg = totalWeightKg;
        this.scheduledSlot = scheduledSlot;
        this.status = PickupStatus.PENDING;
    }

    public String getPickupId() { return pickupId; }
    public String getShipmentId() { return shipmentId; }

    public Address getOriginAddress() { return originAddress; }
    public void setOriginAddress(Address originAddress) { this.originAddress = originAddress; }

    public double getTotalWeightKg() { return totalWeightKg; }
    public void setTotalWeightKg(double totalWeightKg) { this.totalWeightKg = totalWeightKg; }

    public String getScheduledSlot() { return scheduledSlot; }
    public void setScheduledSlot(String scheduledSlot) { this.scheduledSlot = scheduledSlot; }

    public PickupStatus getStatus() { return status; }
    public void setStatus(PickupStatus status) { this.status = status; }

    @Override
    public String toString() {
        String city = (originAddress != null) ? originAddress.getCity() : "N/A";
        return pickupId + " [" + shipmentId + "] | " + city + " | "
                + totalWeightKg + " kg | " + scheduledSlot + " | " + status;
    }
}