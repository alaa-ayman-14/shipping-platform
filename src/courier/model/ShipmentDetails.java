package courier.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ShipmentDetails {
    private final double weight;
    private final double distance;
    private final DeliverySpeed deliverySpeed;
    private final Set<ExtraService> extraServices;

    public ShipmentDetails(double weight,double distance,DeliverySpeed deliverySpeed,Set<ExtraService> extraServices){
        if (weight <= 0){
            throw new IllegalArgumentException("Weight must be greater than zero.");
        }
        if (distance <= 0){
            throw new IllegalArgumentException("Distance must be greater than zero.");
        }
        if (deliverySpeed == null){
            throw new IllegalArgumentException("Delivery speed is required.");
        }
        this.weight = weight;
        this.distance = distance;
        this.deliverySpeed = deliverySpeed;
        if (extraServices == null){
            this.extraServices = Collections.emptySet();
        } else{
            this.extraServices = Collections.unmodifiableSet(
                    new HashSet<>(extraServices)
            );
        }
    }
    public double getWeight(){
        return weight;
    }
    public double getDistance(){
        return distance;
    }
    public DeliverySpeed getDeliverySpeed(){
        return deliverySpeed;
    }
    public Set<ExtraService> getExtraServices(){
        return extraServices;
    }
}
