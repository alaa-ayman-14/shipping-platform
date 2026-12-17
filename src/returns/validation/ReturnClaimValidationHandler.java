package returns.validation;

/**
 * Abstract Handler in the Chain of Responsibility pattern for validating Return and Claim requests.
 * Each handler validates one rule; on failure it stops the chain immediately and returns a rejection reason.
 */
public abstract class ReturnClaimValidationHandler {
    private ReturnClaimValidationHandler next;

    public ReturnClaimValidationHandler setNext(ReturnClaimValidationHandler next) {
        this.next = next;
        return next;
    }

    public final ValidationResult validate(ValidationContext context) {
        ValidationResult result = doValidate(context);
        if (!result.isValid()) {
            return result;
        }
        if (next != null) {
            return next.validate(context);
        }
        return ValidationResult.ok();
    }

    protected abstract ValidationResult doValidate(ValidationContext context);

    public static ReturnClaimValidationHandler buildDefaultReturnChain(int maxReturnDays) {
        ReturnClaimValidationHandler eligibility = new ShipmentEligibilityHandler();
        ReturnClaimValidationHandler status = new ShipmentStatusHandler();
        ReturnClaimValidationHandler window = new ReturnWindowHandler(maxReturnDays);
        ReturnClaimValidationHandler reason = new ReturnReasonHandler();

        eligibility.setNext(status).setNext(window).setNext(reason);
        return eligibility;
    }

    public static ReturnClaimValidationHandler buildDefaultClaimChain(int maxClaimDays) {
        ReturnClaimValidationHandler eligibility = new ShipmentEligibilityHandler();
        ReturnClaimValidationHandler typeRule = new ClaimTypeEligibilityHandler();
        ReturnClaimValidationHandler window = new ClaimWindowHandler(maxClaimDays);
        ReturnClaimValidationHandler description = new ClaimDescriptionHandler();

        eligibility.setNext(typeRule).setNext(window).setNext(description);
        return eligibility;
    }
}
