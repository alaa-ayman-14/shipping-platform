package returns.validation;

/**
 * Result produced by the {@link ReturnClaimValidationHandler} Chain of Responsibility.
 * Captures both the validation outcome and the exact handler that rejected the request.
 */
public class ValidationResult {
    private final boolean valid;
    private final String failedHandlerName;
    private final String message;

    private ValidationResult(boolean valid, String failedHandlerName, String message) {
        this.valid = valid;
        this.failedHandlerName = failedHandlerName;
        this.message = message;
    }

    public static ValidationResult ok() {
        return new ValidationResult(true, null, "Validation passed.");
    }

    public static ValidationResult reject(String failedHandlerName, String message) {
        return new ValidationResult(false, failedHandlerName, message);
    }

    public boolean isValid() { return valid; }
    public String getFailedHandlerName() { return failedHandlerName; }
    public String getMessage() { return message; }
}
