package shipments.state;

import shipments.ShipmentStatus;

import java.util.Collections;
import java.util.Set;

public class ReturnedState extends AbstractShipmentState {

    @Override
    public ShipmentStatus getStatus() {
        return ShipmentStatus.RETURNED;
    }

    @Override
    public Set<ShipmentStatus> getAllowedTransitions() {
        return Collections.emptySet();
    }
}
