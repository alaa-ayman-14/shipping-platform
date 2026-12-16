package shipments;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ParcelBundle implements ShipmentComponent {
    private final String bundleId;
    private final String bundleName;
    private final List<ShipmentComponent> children = new ArrayList<>();

    public ParcelBundle(String bundleId, String bundleName) {
        this.bundleId = bundleId;
        this.bundleName = (bundleName == null || bundleName.trim().isEmpty()) ? "Consolidated Bundle" : bundleName.trim();
    }

    public void add(ShipmentComponent component) {
        if (component == null) {
            throw new IllegalArgumentException("Cannot add null component to bundle.");
        }
        if (component == this) {
            throw new IllegalArgumentException("A bundle cannot contain itself.");
        }
        children.add(component);
    }

    public void remove(ShipmentComponent component) {
        children.remove(component);
    }

    public List<ShipmentComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public String getId() {
        return bundleId;
    }

    @Override
    public String getDescription() {
        return bundleName + " (" + getItemCount() + " items)";
    }

    @Override
    public double getWeightKg() {
        return children.stream().mapToDouble(ShipmentComponent::getWeightKg).sum();
    }

    @Override
    public double getVolumeCm3() {
        return children.stream().mapToDouble(ShipmentComponent::getVolumeCm3).sum();
    }

    @Override
    public int getItemCount() {
        return children.stream().mapToInt(ShipmentComponent::getItemCount).sum();
    }

    @Override
    public String getSummary(String indent) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%s+ Bundle [%s]: %s | Total: %.2f kg | %d item(s)",
                indent, bundleId, bundleName, getWeightKg(), getItemCount()));
        for (ShipmentComponent child : children) {
            sb.append("\n").append(child.getSummary(indent + "   "));
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return String.format("%s - %s (%d items, %.2f kg)", bundleId, bundleName, getItemCount(), getWeightKg());
    }
}