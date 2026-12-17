package courier.strategy;
import courier.model.ShipmentDetails;
import courier.model.PricingConfig;
import courier.model.ExtraService;

public class ExpressPricingStrategy implements PricingStrategy {
    private PricingConfig pricingConfig;
    public ExpressPricingStrategy(PricingConfig pricingConfig){
        if (pricingConfig == null) {
            throw new IllegalArgumentException("Pricing config is required.");
        }

        this.pricingConfig = pricingConfig;
    }

    @Override
    public double calculatePrice(ShipmentDetails shipment){
        double price = pricingConfig.getBasePrice();

        price += shipment.getWeight() * pricingConfig.getPricePerKg();

        price += shipment.getDistance() * pricingConfig.getPricePerKm();

        price += pricingConfig.getExpressExtraCharge();

        if (shipment.getExtraServices().contains(ExtraService.INSURANCE)){
            price += pricingConfig.getInsuranceFee();
        }

        if (shipment.getExtraServices().contains(ExtraService.FRAGILE_PACKAGING)){
            price += pricingConfig.getFragilePackagingFee();
        }

        if (shipment.getExtraServices().contains(ExtraService.CASH_ON_DELIVERY)){
            price += pricingConfig.getCashOnDeliveryFee();
        }

        return price;
    }
    @Override
    public PricingConfig getPricingConfig() {
        return pricingConfig;
    }

    @Override
    public void updatePricingConfig(PricingConfig newPricingConfig) {
        if (newPricingConfig == null) {
            throw new IllegalArgumentException("Pricing config is required.");
        }

        this.pricingConfig = newPricingConfig;
    }
}
