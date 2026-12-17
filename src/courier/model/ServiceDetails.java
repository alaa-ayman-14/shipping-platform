package courier.model;

public class ServiceDetails {

    private final String serviceName;
    private final DeliverySpeed deliverySpeed;
    private final PricingConfig pricingConfig;

    public ServiceDetails(
            String serviceName,
            DeliverySpeed deliverySpeed,
            PricingConfig pricingConfig
    ) {
        this.serviceName = serviceName;
        this.deliverySpeed = deliverySpeed;
        this.pricingConfig = pricingConfig;
    }

    public String getServiceName() {
        return serviceName;
    }

    public DeliverySpeed getDeliverySpeed() {
        return deliverySpeed;
    }

    public PricingConfig getPricingConfig() {
        return pricingConfig;
    }
}
