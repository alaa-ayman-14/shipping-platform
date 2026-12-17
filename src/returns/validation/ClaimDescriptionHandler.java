package returns.validation;

/**
 * Handler 4 (Claims chain):
 * Ensures the claim description contains sufficient detail for staff investigation.
 */
public class ClaimDescriptionHandler extends ReturnClaimValidationHandler {

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        String description = context.getClaimDescription();

        if (description == null || description.trim().length() < 10) {
            return ValidationResult.reject(
                    handlerName,
                    "Please provide a detailed claim description (at least 10 characters)."
            );
        }
        return ValidationResult.ok();
    }
}
