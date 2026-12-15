package dispatch;

public class CapacityValidationHandler extends ValidationHandler {
    private final double maxCapacityKg;

    public CapacityValidationHandler(double maxCapacityKg) {
        this.maxCapacityKg = maxCapacityKg;
    }

    @Override
    protected void check(PickupRequest request) {
        double weight = request.getTotalWeightKg();
        if (weight <= 0) {
            throw new IllegalArgumentException("Validation Failed: Shipment weight must be greater than 0 kg.");
        }
        if (weight > maxCapacityKg) {
            throw new IllegalArgumentException(
                    "Validation Failed: Total weight (" + weight + " kg) exceeds van capacity limit (" + maxCapacityKg + " kg).");
        }
    }
}