package returns.validation;

import shipments.ShipmentStatus;

/**
 * Handler 2 (Returns chain):
 * Ensures the shipment is currently in a return-eligible lifecycle state ({@link ShipmentStatus#DELIVERED}).
 */
public class ShipmentStatusHandler extends ReturnClaimValidationHandler {

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        ShipmentStatus status = context.getShipment().getStatus();

        if (status != ShipmentStatus.DELIVERED) {
            return ValidationResult.reject(
                    handlerName,
                    "Shipment " + context.getShipment().getShipmentId()
                            + " has status [" + status.getDisplayName()
                            + "]. Only Delivered shipments are eligible for return."
            );
        }
        return ValidationResult.ok();
    }
}
