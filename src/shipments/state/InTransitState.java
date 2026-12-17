package shipments.state;

import shipments.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class InTransitState extends AbstractShipmentState {
    private static final Set<ShipmentStatus> ALLOWED = EnumSet.of(
            ShipmentStatus.OUT_FOR_DELIVERY,
            ShipmentStatus.DELIVERY_FAILED,
            ShipmentStatus.RETURNED
    );

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.IN_TRANSIT;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return ALLOWED;
    }
}
