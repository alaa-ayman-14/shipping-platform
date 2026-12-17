package shipments.state;

import shipments.Shipment;
import shipments.ShipmentStatus;

import java.util.Set;

/**
 * State pattern interface controlling allowed lifecycle transitions for a {@link Shipment}.
 */
public interface ShipmentState {
    ShipmentStatus getStatus();

    Set<ShipmentStatus> getAllowedTransitions();

    ShipmentState transitionTo(Shipment shipment, ShipmentStatus targetStatus);

    default boolean canTransitionTo(ShipmentStatus targetStatus) {
        return targetStatus != null && getAllowedTransitions().contains(targetStatus);
    }
}
