package shipments;

public class Parcel implements ShipmentComponent {
    private final String parcelId;
    private final String contents;
    private final double weightKg;
    private final double lengthCm;
    private final double widthCm;
    private final double heightCm;

    public Parcel(String parcelId, String contents, double weightKg,
                  double lengthCm, double widthCm, double heightCm) {
        if (weightKg <= 0 || lengthCm <= 0 || widthCm <= 0 || heightCm <= 0) {
            throw new IllegalArgumentException("Parcel weight and dimensions must be positive.");
        }
        this.parcelId = parcelId;
        this.contents = (contents == null || contents.trim().isEmpty()) ? "General Goods" : contents.trim();
        this.weightKg = weightKg;
        this.lengthCm = lengthCm;
        this.widthCm = widthCm;
        this.heightCm = heightCm;
    }

    @Override
    public String getId() {
        return parcelId;
    }

    @Override
    public String getDescription() {
        return contents;
    }

    @Override
    public double getWeightKg() {
        return weightKg;
    }

    @Override
    public double getVolumeCm3() {
        return lengthCm * widthCm * heightCm;
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    @Override
    public String getSummary(String indent) {
        return String.format("%s- Parcel [%s]: %s | %.2f kg | %.0fx%.0fx%.0f cm",
                indent, parcelId, contents, weightKg, lengthCm, widthCm, heightCm);
    }

    @Override
    public String toString() {
        return String.format("%s - %s (%.2f kg)", parcelId, contents, weightKg);
    }
}