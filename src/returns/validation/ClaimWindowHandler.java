package returns.validation;

import shipments.Shipment;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Handler 3 (Claims chain):
 * Ensures the claim is filed within the permitted claim filing window (e.g., 30 days).
 */
public class ClaimWindowHandler extends ReturnClaimValidationHandler {
    private final int maxClaimDays;

    public ClaimWindowHandler(int maxClaimDays) {
        this.maxClaimDays = maxClaimDays;
    }

    @Override
    protected ValidationResult doValidate(ValidationContext context) {
        String handlerName = getClass().getSimpleName();
        Shipment shipment = context.getShipment();

        LocalDateTime referenceTime = (shipment.getDeliveredAt() != null)
                ? shipment.getDeliveredAt()
                : shipment.getCreatedAt();
        long daysElapsed = ChronoUnit.DAYS.between(referenceTime, context.getRequestTime());

        if (daysElapsed > maxClaimDays) {
            return ValidationResult.reject(
                    handlerName,
                    String.format("Claim filing window expired for %s (%d days elapsed; max allowed: %d days).",
                            shipment.getShipmentId(), daysElapsed, maxClaimDays)
            );
        }
        return ValidationResult.ok();
    }
}
