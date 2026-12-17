package returns.validation;

/**
 * Exception thrown when a return or claim request fails a {@link ReturnClaimValidationHandler}
 * in the Chain of Responsibility. Exposes the exact handler that stopped processing.
 */
public class ReturnClaimValidationException extends IllegalArgumentException {
    private final String failedHandlerName;

    public ReturnClaimValidationException(String failedHandlerName, String message) {
        super(message);
        this.failedHandlerName = failedHandlerName;
    }

    public String getFailedHandlerName() {
        return failedHandlerName;
    }
}
