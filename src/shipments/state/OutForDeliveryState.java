package shipments.state;

import shipments.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class OutForDeliveryState extends AbstractShipmentState {
    private static final Set<ShipmentStatus> ALLOWED = EnumSet.of(
            ShipmentStatus.DELIVERED,
            ShipmentStatus.DELIVERY_FAILED
    );

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.OUT_FOR_DELIVERY;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return ALLOWED;
    }
}
