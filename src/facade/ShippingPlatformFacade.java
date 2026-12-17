package facade;

import auth.*;
import dispatch.DispatchInvoker;
import dispatch.PickupRequest;
import shipments.Shipment;
import shipments.ShipmentBuilder;
import shipments.ShipmentComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import courier.model.Courier;
import courier.model.CourierService;
import courier.model.ServiceDetails;
import courier.service.CourierManagementService;
import courier.repository.JsonCourierRepository;
import courier.factory.CourierFactory;

import courier.model.DeliverySpeed;
import courier.model.ExtraService;
import courier.model.ShipmentDetails;
import java.util.EnumSet;

public class ShippingPlatformFacade {
    private final AuthService authService;
    private final DispatchInvoker dispatchInvoker;
    private final ShipmentService realShipmentService;
    private final List<Shipment> createdShipments = new ArrayList<>();
    private final CourierManagementService courierManagementService;

    public ShippingPlatformFacade() {
        this.authService = new AuthService();
        this.dispatchInvoker = new DispatchInvoker();
        this.realShipmentService = new RealShipmentService(dispatchInvoker);

        JsonCourierRepository courierRepository = new JsonCourierRepository();

        // Check if courier data already exists
        List<Courier> existingCouriers = courierRepository.loadAll();

        // Create default couriers only on first initialization
        if (existingCouriers.isEmpty()) {
            List<Courier> defaultCouriers =
                    CourierFactory.createDefaultCouriers();

            courierRepository.saveAll(defaultCouriers);
        }

        // Load saved couriers into the management service
        this.courierManagementService =
                new CourierManagementService(courierRepository);
    }

    public User login(String email, String password) {
        return authService.login(email, password);
    }

    public User register(String name, String email, String password, Role role) {
        return authService.register(name, email, password, role);
    }

    public void logout() {
        authService.logout();
    }

    public User getCurrentUser() {
        return authService.getCurrentUser();
    }

    public List<Address> getCurrentUserAddresses() {
        User user = authService.getCurrentUser();
        if (user == null) return List.of();
        return authService.getUserAddresses(user.getUserId());
    }

    public Address addAddress(String label, String contactName, String phone,
                              String street, String city, String country) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");
        String id = "ADDR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Address address = new Address(id, label, contactName, phone, street, city, country);
        authService.addAddress(user.getUserId(), address);
        return address;
    }

    public Address cloneAddress(String addressId) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");
        return authService.cloneAddress(user.getUserId(), addressId);
    }

    public ShipmentService getProtectedService() {
        return new ShipmentServiceProxy(realShipmentService, authService.getCurrentUser());
    }

    // --- Shipment Creation & Consolidation Operations (Composite + Builder) ---

    public Shipment createShipment(
            Address sender,
            Address recipient,
            ShipmentComponent cargo,
            String courierName,
            String serviceName,
            double distance,
            String pickupSlot,
            boolean insured,
            boolean fragile,
            boolean cod) {

        // Find the selected active courier
        Courier selectedCourier = null;

        for (Courier courier : courierManagementService.getAllCouriers()) {
            if (courier.isActive()
                    && courier.getCourierName().equalsIgnoreCase(courierName)) {
                selectedCourier = courier;
                break;
            }
        }

        if (selectedCourier == null) {
            throw new IllegalArgumentException("Selected courier is unavailable.");
        }

        // Find the selected service
        CourierService selectedService = null;

        for (CourierService service : selectedCourier.getServices()) {
            if (service.getServiceName().equalsIgnoreCase(serviceName)) {
                selectedService = service;
                break;
            }
        }

        if (selectedService == null) {
            throw new IllegalArgumentException("Selected service is unavailable.");
        }

        // Collect selected extra services
        EnumSet<ExtraService> extras = EnumSet.noneOf(ExtraService.class);

        if (insured) {
            extras.add(ExtraService.INSURANCE);
        }

        if (fragile) {
            extras.add(ExtraService.FRAGILE_PACKAGING);
        }

        if (cod) {
            extras.add(ExtraService.CASH_ON_DELIVERY);
        }

        // Prepare shipment details for the pricing strategy
        ShipmentDetails shipmentDetails = new ShipmentDetails(
                cargo.getWeightKg(),
                distance,
                selectedService.getDeliverySpeed(),
                extras
        );

        // Calculate the actual price using Strategy Pattern
        double estimatedCost = selectedService
                .getPricingStrategy()
                .calculatePrice(shipmentDetails);

        // Build the shipment
        Shipment shipment = new ShipmentBuilder()
                .fromSender(sender)
                .toRecipient(recipient)
                .withCargo(cargo)
                .viaCourier(courierName, serviceName)
                .withEstimatedCost(estimatedCost)
                .atPickupSlot(pickupSlot)
                .withInsurance(insured)
                .withFragileHandling(fragile)
                .withCashOnDelivery(cod)
                .build();

        // Enforce Role Protection Proxy
        getProtectedService().bookShipment(shipment.getShipmentId());

        createdShipments.add(shipment);

        // Automatically enqueue pickup request
        String pickupId = "PCK-" + (1001 + createdShipments.size());

        PickupRequest pickupRequest = new PickupRequest(
                pickupId,
                shipment.getShipmentId(),
                shipment.getSenderAddress(),
                shipment.getTotalWeightKg(),
                shipment.getPickupSlot()
        );

        dispatchInvoker.addPickup(pickupRequest);

        return shipment;
    }

    public List<Shipment> getCreatedShipments() {
        return Collections.unmodifiableList(createdShipments);
    }

    // --- Pickup & Dispatch Operations ---

    public List<PickupRequest> getAllPickups() {
        return dispatchInvoker.getPickups();
    }

    public List<String> getDispatchAuditLog() {
        return dispatchInvoker.getAuditLog();
    }

    public boolean canUndoDispatchAction() {
        return dispatchInvoker.canUndo();
    }

    public String confirmPickup(String pickupId) {
        User user = authService.getCurrentUser();
        String actor = (user != null) ? user.getName() : "Unknown";
        return getProtectedService().confirmPickup(pickupId, actor);
    }

    public String reschedulePickup(String pickupId, String newSlot) {
        User user = authService.getCurrentUser();
        String actor = (user != null) ? user.getName() : "Unknown";
        return getProtectedService().reschedulePickup(pickupId, newSlot, actor);
    }

    public String cancelPickup(String pickupId) {
        User user = authService.getCurrentUser();
        String actor = (user != null) ? user.getName() : "Unknown";
        return getProtectedService().cancelPickup(pickupId, actor);
    }

    public String undoLastDispatchAction() {
        User user = authService.getCurrentUser();
        if (user == null) {
            throw new SecurityException("Access denied: No user is logged in.");
        }
        if (user.getRole() != Role.DISPATCHER && user.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied for " + user.getRole() + ": Only Dispatchers or Admins can undo actions.");
        }
        dispatchInvoker.undoLastAction(user.getName());
        return "Last dispatch action undone.";
    }

    // --- Courier Management Operations ---

    public List<Courier> getAllCouriers() {
        return courierManagementService.getAllCouriers();
    }

    public Courier addCourier(String courierName, List<ServiceDetails> services) {
        ensureAdmin();
        return courierManagementService.addCourier(courierName, services);
    }

    public CourierService addCourierService(
            String courierId,
            String serviceName,
            courier.model.DeliverySpeed deliverySpeed,
            courier.model.PricingConfig pricingConfig) {

        ensureAdmin();

        return courierManagementService.addService(
                courierId,
                serviceName,
                deliverySpeed,
                pricingConfig
        );
    }

    public void updateCourierServicePricing(
            String courierId,
            String serviceId,
            courier.model.PricingConfig newPricingConfig
    ) {
        ensureAdmin();

        courierManagementService.updateServicePricing(
                courierId,
                serviceId,
                newPricingConfig
        );
    }

    public void updateCourierStatus(String courierId, boolean active) {
        ensureAdmin();

        courierManagementService.updateCourierStatus(courierId, active);
    }

    private void ensureAdmin() {
        User user = authService.getCurrentUser();

        if (user == null || user.getRole() != Role.ADMIN) {
            throw new SecurityException(
                    "Access denied: Only admins can manage courier services."
            );
        }
    }

    public Address updateAddress(String addressId, String label, String contactName,
                                 String phone, String street, String city, String country) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");

        for (Address addr : authService.getUserAddresses(user.getUserId())) {
            if (addr.getAddressId().equals(addressId)) {
                addr.setLabel(label);
                addr.setContactName(contactName);
                addr.setPhone(phone);
                addr.setStreet(street);
                addr.setCity(city);
                addr.setCountry(country);
                return addr;
            }
        }
        throw new IllegalArgumentException("Address not found: " + addressId);
    }

    public boolean deleteAddress(String addressId) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");
        return authService.getUserAddresses(user.getUserId())
                .removeIf(addr -> addr.getAddressId().equals(addressId));
    }
}