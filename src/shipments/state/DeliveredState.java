package shipments.state;

import shipments.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class DeliveredState extends AbstractShipmentState {
    private static final Set<ShipmentStatus> ALLOWED = EnumSet.of(ShipmentStatus.RETURNED);

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.DELIVERED;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return ALLOWED;
    }
}
