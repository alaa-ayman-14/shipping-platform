package returns.validation;

import auth.Role;
import auth.User;
import shipments.Shipment;

/**
 * Handler 1 (shared by both Returns and Claims chains):
 * Verifies shipment existence, user role/ownership eligibility, and duplicate-request prevention.
 */
public class ShipmentEligibilityHandler extends ReturnClaimValidationHandler {

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        User requester = context.getRequester();
        Shipment shipment = context.getShipment();

        if (requester == null) {
            return ValidationResult.reject(handlerName, "Authentication required to submit a request.");
        }

        Role role = requester.getRole();
        if (role != Role.CUSTOMER && role != Role.MERCHANT && role != Role.ADMIN) {
            return ValidationResult.reject(handlerName,
                    "Role [" + role + "] is not authorized to submit customer returns or claims.");
        }

        if (shipment == null) {
            return ValidationResult.reject(handlerName, "Referenced shipment does not exist.");
        }

        if (role == Role.CUSTOMER && shipment.getCustomerId() != null
                && !shipment.getCustomerId().equalsIgnoreCase(requester.getUserId())) {
            return ValidationResult.reject(handlerName,
                    "Customers may only submit requests for their own shipments (" + shipment.getShipmentId() + ").");
        }

        if (context.getKind() == ValidationContext.RequestKind.RETURN && context.hasActiveReturn()) {
            return ValidationResult.reject(handlerName,
                    "An active return request already exists for shipment " + shipment.getShipmentId() + ".");
        }

        if (context.getKind() == ValidationContext.RequestKind.CLAIM && context.hasDuplicateOpenClaim()) {
            return ValidationResult.reject(handlerName,
                    "An open " + context.getClaimType() + " claim already exists for shipment " + shipment.getShipmentId() + ".");
        }

        return ValidationResult.ok();
    }
}
