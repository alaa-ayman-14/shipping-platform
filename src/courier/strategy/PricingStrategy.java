package courier.strategy;

import courier.model.ShipmentDetails;
import courier.model.PricingConfig;

public interface PricingStrategy {
    double calculatePrice(ShipmentDetails shipment);
    PricingConfig getPricingConfig();
    void updatePricingConfig(PricingConfig newPricingConfig);
}