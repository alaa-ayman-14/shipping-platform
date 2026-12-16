package shipments;

public interface ShipmentComponent {
    String getId();
    String getDescription();
    double getWeightKg();
    double getVolumeCm3();
    int getItemCount();
    String getSummary(String indent);
}