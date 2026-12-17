package returns.validation;

import returns.ClaimType;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;

/**
 * Handler 2 (Claims chain):
 * Checks that the requested {@link ClaimType} is valid for the shipment's current state and tracking events.
 */
public class ClaimTypeEligibilityHandler extends ReturnClaimValidationHandler {

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        ClaimType claimType = context.getClaimType();
        ShipmentStatus status = context.getShipment().getStatus();

        if (claimType == null) {
            return ValidationResult.reject(handlerName, "Claim type is required.");
        }

        switch (claimType) {
            case DAMAGED_PARCEL -> {
                if (status != ShipmentStatus.DELIVERED
                        && status != ShipmentStatus.DELIVERY_FAILED
                        && status != ShipmentStatus.RETURNED) {
                    return ValidationResult.reject(
                            handlerName,
                            "Damaged Parcel claims require the parcel to be Delivered, Delivery Failed, or Returned (current: "
                                    + status.getDisplayName() + ")."
                    );
                }
            }
            case LOST_SHIPMENT -> {
                if (status == ShipmentStatus.CREATED
                        || status == ShipmentStatus.DELIVERED
                        || status == ShipmentStatus.RETURNED) {
                    return ValidationResult.reject(
                            handlerName,
                            "Lost Shipment claims apply only to shipments in transit or failed delivery (current: "
                                    + status.getDisplayName() + ")."
                    );
                }
            }
            case LATE_DELIVERY -> {
                if (status == ShipmentStatus.CREATED) {
                    return ValidationResult.reject(
                            handlerName,
                            "Cannot file a Late Delivery claim before the shipment has been picked up."
                    );
                }
                boolean hasDelayException = context.getTrackingHistory().stream()
                        .anyMatch(TrackingEvent::isExceptionEvent);
                if (status == ShipmentStatus.PICKED_UP && !hasDelayException) {
                    return ValidationResult.reject(
                            handlerName,
                            "Late Delivery claims require the shipment to be in transit/delayed or delivered late."
                    );
                }
            }
        }
        return ValidationResult.ok();
    }
}
