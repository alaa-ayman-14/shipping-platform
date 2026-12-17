package courier.model;
import courier.strategy.PricingStrategy;

public class CourierService {
    private final String serviceId;
    private final String serviceName;
    private final DeliverySpeed deliverySpeed;
    private final PricingStrategy pricingStrategy;

    public CourierService(String serviceId,String serviceName,DeliverySpeed deliverySpeed,PricingStrategy pricingStrategy){
        if (serviceId == null || serviceId.isBlank()){
            throw new IllegalArgumentException("Service ID is required.");
        }

        if (serviceName == null || serviceName.isBlank()){
            throw new IllegalArgumentException("Service name is required.");
        }

        if (deliverySpeed == null || pricingStrategy == null){
            throw new IllegalArgumentException("Speed and pricing strategy are required.");
        }

        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.deliverySpeed = deliverySpeed;
        this.pricingStrategy = pricingStrategy;
    }

    public String getServiceId(){
        return serviceId;
    }

    public String getServiceName(){
        return serviceName;
    }

    public DeliverySpeed getDeliverySpeed(){
        return deliverySpeed;
    }

    public PricingStrategy getPricingStrategy(){
        return pricingStrategy;
    }


}
