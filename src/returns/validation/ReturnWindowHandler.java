package returns.validation;

import shipments.Shipment;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Handler 3 (Returns chain):
 * Validates that the return request falls within the allowed return window (e.g., 14 days after delivery).
 */
public class ReturnWindowHandler extends ReturnClaimValidationHandler {
    private final int maxReturnDays;

    public ReturnWindowHandler(int maxReturnDays) {
        this.maxReturnDays = maxReturnDays;
    }

    public int getMaxReturnDays() {
        return maxReturnDays;
    }

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        Shipment shipment = context.getShipment();

        LocalDateTime referenceTime = (shipment.getDeliveredAt() != null)
                ? shipment.getDeliveredAt()
                : shipment.getCreatedAt();
        long daysElapsed = ChronoUnit.DAYS.between(referenceTime, context.getRequestTime());

        if (daysElapsed > maxReturnDays) {
            return ValidationResult.reject(
                    handlerName,
                    String.format("Return window expired for %s: delivered %d days ago (max allowed: %d days).",
                            shipment.getShipmentId(), daysElapsed, maxReturnDays)
            );
        }
        return ValidationResult.ok();
    }
}
