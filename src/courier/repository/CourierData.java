package courier.repository;
import courier.model.DeliverySpeed;
import java.util.ArrayList;
import java.util.List;

public class CourierData {
    private String courierId;
    private String courierName;
    private boolean active;
    private List<ServiceData> services;

    public CourierData() {
        this.services = new ArrayList<>();
    }

    public CourierData(
            String courierId,
            String courierName,
            boolean active,
            List<ServiceData> services
    ) {
        this.courierId = courierId;
        this.courierName = courierName;
        this.active = active;
        this.services = services;
    }

    public String getCourierId() {
        return courierId;
    }

    public String getCourierName() {
        return courierName;
    }

    public boolean isActive() {
        return active;
    }

    public List<ServiceData> getServices() {
        return services;
    }

    public static class ServiceData {

        private String serviceId;
        private String serviceName;
        private DeliverySpeed deliverySpeed;
        private PricingConfigData pricingConfig;
        public ServiceData() {
        }

        public ServiceData(
                String serviceId,
                String serviceName,
                DeliverySpeed deliverySpeed,
                PricingConfigData pricingConfig
        ) {
            this.serviceId = serviceId;
            this.serviceName = serviceName;
            this.deliverySpeed = deliverySpeed;
            this.pricingConfig = pricingConfig;
        }

        public String getServiceId() {
            return serviceId;
        }

        public String getServiceName() {
            return serviceName;
        }

        public DeliverySpeed getDeliverySpeed() {
            return deliverySpeed;
        }

        public PricingConfigData getPricingConfig() {
            return pricingConfig;
        }
    }

    public static class PricingConfigData {

        private double basePrice;
        private double pricePerKg;
        private double pricePerKm;
        private double expressExtraCharge;
        private double insuranceFee;
        private double fragilePackagingFee;
        private double cashOnDeliveryFee;

        public PricingConfigData() {
        }

        public PricingConfigData(
                double basePrice,
                double pricePerKg,
                double pricePerKm,
                double expressExtraCharge,
                double insuranceFee,
                double fragilePackagingFee,
                double cashOnDeliveryFee
        ) {
            this.basePrice = basePrice;
            this.pricePerKg = pricePerKg;
            this.pricePerKm = pricePerKm;
            this.expressExtraCharge = expressExtraCharge;
            this.insuranceFee = insuranceFee;
            this.fragilePackagingFee = fragilePackagingFee;
            this.cashOnDeliveryFee = cashOnDeliveryFee;
        }

        public double getBasePrice() {
            return basePrice;
        }

        public double getPricePerKg() {
            return pricePerKg;
        }

        public double getPricePerKm() {
            return pricePerKm;
        }

        public double getExpressExtraCharge() {
            return expressExtraCharge;
        }

        public double getInsuranceFee() {
            return insuranceFee;
        }

        public double getFragilePackagingFee() {
            return fragilePackagingFee;
        }

        public double getCashOnDeliveryFee() {
            return cashOnDeliveryFee;
        }
    }

}
