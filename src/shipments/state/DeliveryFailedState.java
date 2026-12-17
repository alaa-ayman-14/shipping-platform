package shipments.state;

import shipments.ShipmentStatus;

import java.util.EnumSet;
import java.util.Set;

public class DeliveryFailedState extends AbstractShipmentState {
    private static final Set<ShipmentStatus> ALLOWED = EnumSet.of(
            ShipmentStatus.OUT_FOR_DELIVERY,
            ShipmentStatus.IN_TRANSIT,
            ShipmentStatus.RETURNED
    );

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.DELIVERY_FAILED;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return ALLOWED;
    }
}
