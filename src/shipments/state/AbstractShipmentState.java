package shipments.state;

import shipments.Shipment;
import shipments.ShipmentStatus;

import java.util.Set;

/**
 * Base state implementation enforcing transition validation and centralizing state instantiation.
 */
public abstract class AbstractShipmentState implements ShipmentState {

    @Override
    public ShipmentState transitionTo(Shipment shipment, ShipmentStatus targetStatus) {
        if (targetStatus == null) {
            throw new IllegalArgumentException("Target shipment status cannot be null.");
        }
        if (targetStatus == getStatus()) {
            return this;
        }
        if (!canTransitionTo(targetStatus)) {
            throw new IllegalStateException(
                    "Invalid shipment status transition for " + shipment.getShipmentId()
                            + ": cannot move from [" + getStatus().getDisplayName()
                            + "] to [" + targetStatus.getDisplayName() + "]. Allowed: "
                            + formatAllowedTransitions()
            );
        }
        return createStateFor(targetStatus, shipment);
    }

    protected ShipmentState createStateFor(ShipmentStatus status, Shipment shipment) {
        return switch (status) {
            case CREATED -> new CreatedState();
            case PICKED_UP -> new PickedUpState();
            case IN_TRANSIT -> new InTransitState();
            case OUT_FOR_DELIVERY -> new OutForDeliveryState();
            case DELIVERED -> {
                shipment.markDeliveredTimestamp();
                yield new DeliveredState();
            }
            case DELIVERY_FAILED -> new DeliveryFailedState();
            case RETURNED -> new ReturnedState();
        };
    }

    private String formatAllowedTransitions() {
        Set<ShipmentStatus> allowed = getAllowedTransitions();
        return allowed.isEmpty() ? "None (terminal state)" : allowed.toString();
    }
}
