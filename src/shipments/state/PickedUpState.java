package shipments.state;

import shipments.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class PickedUpState extends AbstractShipmentState {
    private static final Set<ShipmentStatus> ALLOWED = EnumSet.of(ShipmentStatus.IN_TRANSIT);

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.PICKED_UP;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return ALLOWED;
    }
}
