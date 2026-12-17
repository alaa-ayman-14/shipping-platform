package returns.validation;

import returns.ReturnReason;

/**
 * Handler 4 (Returns chain):
 * Validates that a return reason is selected and supporting comments are provided.
 */
public class ReturnReasonHandler extends ReturnClaimValidationHandler {

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        ReturnReason reason = context.getReturnReason();
        String comments = context.getComments();

        if (reason == null) {
            return ValidationResult.reject(handlerName, "A return reason must be selected.");
        }
        if (comments == null || comments.trim().length() < 5) {
            return ValidationResult.reject(
                    handlerName,
                    "Please provide brief return details (at least 5 characters) for reason: " + reason.getDisplayName() + "."
            );
        }
        return ValidationResult.ok();
    }
}
