package courier.service;
import courier.model.*;
import courier.repository.CourierRepository;
import courier.strategy.StandardPricingStrategy;
import courier.strategy.ExpressPricingStrategy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
public class CourierManagementService {

    private final List<Courier> couriers;
    private final CourierRepository repository;

    // Constructor for in-memory use (such as CourierFactory)
    public CourierManagementService(List<Courier> couriers) {
        this.couriers = new ArrayList<>(couriers);
        this.repository = null;
    }

    // Constructor for loading and saving data using JSON
    public CourierManagementService(CourierRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository is required.");
        }

        this.repository = repository;
        this.couriers = new ArrayList<>(repository.loadAll());
    }

    // Save changes to JSON
    private void saveChanges() {
        if (repository != null) {
            repository.saveAll(couriers);
        }
    }

    // Add a new courier with an automatically generated ID
    public Courier addCourier(String courierName, List<ServiceDetails> services) {

        if (courierName == null || courierName.trim().isEmpty()) {
            throw new IllegalArgumentException("Courier name is required.");
        }

        if (services == null || services.isEmpty()) {
            throw new IllegalArgumentException(
                    "A courier must have at least one service."
            );
        }

        String courierId = UUID.randomUUID().toString();
        Courier courier = new Courier(courierId, courierName);

        for (ServiceDetails details : services) {
            if (details == null) {
                throw new IllegalArgumentException("Service details are required.");
            }

            CourierService service = createService(
                    details.getServiceName(),
                    details.getDeliverySpeed(),
                    details.getPricingConfig()
            );

            courier.addService(service);
        }

        couriers.add(courier);
        saveChanges();

        return courier;
    }

    // Add a service with an automatically generated ID
    public CourierService addService(
            String courierId,
            String serviceName,
            DeliverySpeed deliverySpeed,
            PricingConfig pricingConfig
    ) {

        Courier selectedCourier = null;

        for (Courier courier : couriers) {
            if (courier.getCourierId().equalsIgnoreCase(courierId)) {
                selectedCourier = courier;
                break;
            }
        }

        if (selectedCourier == null) {
            throw new IllegalArgumentException("Courier not found.");
        }

        CourierService newService = createService(
                serviceName,
                deliverySpeed,
                pricingConfig
        );

        selectedCourier.addService(newService);
        saveChanges();

        return newService;
    }

    private CourierService createService(
            String serviceName,
            DeliverySpeed deliverySpeed,
            PricingConfig pricingConfig
    ) {

        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("Service name is required.");
        }

        if (deliverySpeed == null || pricingConfig == null) {
            throw new IllegalArgumentException(
                    "Delivery speed and pricing configuration are required."
            );
        }

        String serviceId = UUID.randomUUID().toString();

        if (deliverySpeed == DeliverySpeed.STANDARD) {
            return new CourierService(
                    serviceId,
                    serviceName,
                    deliverySpeed,
                    new StandardPricingStrategy(pricingConfig)
            );
        }

        return new CourierService(
                serviceId,
                serviceName,
                deliverySpeed,
                new ExpressPricingStrategy(pricingConfig)
        );
    }

    public void updateServicePricing(
            String courierId,
            String serviceId,
            PricingConfig newPricingConfig
    ) {
        if (newPricingConfig == null) {
            throw new IllegalArgumentException("Pricing config is required.");
        }

        Courier selectedCourier = null;

        for (Courier courier : couriers) {
            if (courier.getCourierId().equalsIgnoreCase(courierId)) {
                selectedCourier = courier;
                break;
            }
        }

        if (selectedCourier == null) {
            throw new IllegalArgumentException("Courier not found.");
        }

        CourierService selectedService = null;

        for (CourierService service : selectedCourier.getServices()) {
            if (service.getServiceId().equalsIgnoreCase(serviceId)) {
                selectedService = service;
                break;
            }
        }

        if (selectedService == null) {
            throw new IllegalArgumentException("Service not found.");
        }

        selectedService.getPricingStrategy().updatePricingConfig(newPricingConfig);

        saveChanges();
    }

    public void updateCourierStatus(String courierId, boolean active) {

        if (courierId == null || courierId.trim().isEmpty()) {
            throw new IllegalArgumentException("Courier ID is required.");
        }

        Courier selectedCourier = null;

        for (Courier courier : couriers) {
            if (courier.getCourierId().equalsIgnoreCase(courierId)) {
                selectedCourier = courier;
                break;
            }
        }

        if (selectedCourier == null) {
            throw new IllegalArgumentException("Courier not found.");
        }

        selectedCourier.setActive(active);

        saveChanges();
    }

    public List<Courier> getAllCouriers() {
        return Collections.unmodifiableList(couriers);
    }
}
