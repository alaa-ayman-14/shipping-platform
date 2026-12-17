package facade;

import auth.*;
import dispatch.DispatchInvoker;
import dispatch.PickupRequest;
import returns.*;
import returns.validation.ValidationResult;
import shipments.Parcel;
import shipments.Shipment;
import shipments.ShipmentBuilder;
import shipments.ShipmentComponent;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;
import tracking.TrackingService;
import tracking.observer.CustomerNotification;
import tracking.observer.ShipmentObserver;

import java.time.LocalDateTime;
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

import courier.model.ExtraService;
import courier.model.ShipmentDetails;
import java.util.EnumSet;

public class ShippingPlatformFacade {
    private final AuthService authService;
    private final DispatchInvoker dispatchInvoker;
    private final ShipmentService realShipmentService;
    private final List<Shipment> createdShipments = new ArrayList<>();
    private final CourierManagementService courierManagementService;
    private final TrackingService trackingService;
    private final ReturnClaimService returnClaimService;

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

        // Initialize Tracking & Returns/Claims services integrated with existing modules
        this.trackingService = new TrackingService();
        this.returnClaimService = new ReturnClaimService(trackingService, dispatchInvoker);

        seedDemoShipments();
    }

    private void seedDemoShipments() {
        User merchant = authService.getUserByEmail("merchant@ship.com");
        User customer = authService.getUserByEmail("customer@ship.com");
        if (merchant == null || customer == null) {
            return;
        }
        List<Address> merchantAddresses = authService.getUserAddresses(merchant.getUserId());
        List<Address> customerAddresses = authService.getUserAddresses(customer.getUserId());
        if (merchantAddresses.isEmpty() || customerAddresses.isEmpty()) {
            return;
        }

        Address warehouse = merchantAddresses.get(0);
        Address customerHome = customerAddresses.get(0);
        Address dokkiBranch = new Address("ADDR-102", "Dokki Branch", "Nile Store", "0100000003",
                "8 Tahrir St, Dokki", "Giza", "Egypt");

        LocalDateTime now = LocalDateTime.now();

        // 1 & 2: Shipments linked to existing seeded pickups PCK-1001 & PCK-1002 (in CREATED state)
        Shipment shp1001 = new ShipmentBuilder()
                .withShipmentId("SHP-1001")
                .withTrackingNumber("FED-1001PCK")
                .fromSender(warehouse)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-1", "Office Electronics", 12.5, 40, 30, 20))
                .viaCourier("FedEx", "FedEx Standard")
                .withEstimatedCost(112.5)
                .atPickupSlot("2026-12-20 11:00")
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusHours(5))
                .build();
        createdShipments.add(shp1001);
        trackingService.registerShipment(shp1001);

        Shipment shp1002 = new ShipmentBuilder()
                .withShipmentId("SHP-1002")
                .withTrackingNumber("DHL-1002PCK")
                .fromSender(dokkiBranch)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-2", "Home Appliances", 28.0, 55, 40, 35))
                .viaCourier("DHL Express", "DHL Standard")
                .withEstimatedCost(264.0)
                .atPickupSlot("2026-12-20 14:30")
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusHours(4))
                .build();
        createdShipments.add(shp1002);
        trackingService.registerShipment(shp1002);

        // 3: Delivered FedEx shipment (2 days ago) - eligible for Return & Damaged Parcel Claim
        Shipment shp2001 = new ShipmentBuilder()
                .withShipmentId("SHP-2001")
                .withTrackingNumber("FED-2001DEMO")
                .fromSender(warehouse)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-3", "Mechanical Keyboard & Mouse", 2.2, 45, 20, 10))
                .viaCourier("FedEx", "FedEx Express")
                .withEstimatedCost(95.0)
                .atPickupSlot("2026-12-14 10:00")
                .withInsurance(true)
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusDays(3))
                .build();
        createdShipments.add(shp2001);
        trackingService.registerShipment(shp2001);
        trackingService.ingestCarrierRawEvent("SHP-2001", "PU", "CAI-HUB", "Picked up by FedEx Express", now.minusDays(3).plusHours(2));
        trackingService.ingestCarrierRawEvent("SHP-2001", "IT", "CAI-SORT", "Departed Cairo Sort Facility", now.minusDays(2).minusHours(12));
        trackingService.ingestCarrierRawEvent("SHP-2001", "OD", "NASR-DEPOT", "On FedEx vehicle for delivery", now.minusDays(2).minusHours(4));
        trackingService.ingestCarrierRawEvent("SHP-2001", "DL", "NASR-DEPOT", "Delivered to Omar Hassan", now.minusDays(2));

        // 4: In-Transit DHL shipment with Delay Exception - eligible for Late Delivery / Lost Claim, ineligible for Return
        Shipment shp2002 = new ShipmentBuilder()
                .withShipmentId("SHP-2002")
                .withTrackingNumber("DHL-2002DEMO")
                .fromSender(warehouse)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-4", "Studio Headphones", 1.4, 28, 22, 14))
                .viaCourier("DHL Express", "DHL Express")
                .withEstimatedCost(140.0)
                .atPickupSlot("2026-12-15 12:00")
                .withFragileHandling(true)
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusDays(2))
                .build();
        createdShipments.add(shp2002);
        trackingService.registerShipment(shp2002);
        trackingService.ingestCarrierRawEvent("SHP-2002", "PU_DONE", "CAIRO_GATEWAY", "Collected by DHL courier", now.minusDays(2).plusHours(2));
        trackingService.ingestCarrierRawEvent("SHP-2002", "PL_TRANSIT", "CAIRO_AIR_HUB", "Arrived at DHL Cairo hub", now.minusDays(1).minusHours(6));
        trackingService.ingestCarrierRawEvent("SHP-2002", "OH_HOLD", "CAIRO_AIR_HUB", "Customs & weather hold (+24h delay)", now.minusHours(10));

        // 5: Delivery Failed Aramex shipment - shows Aramex numeric code adapter & failure exception
        Shipment shp2003 = new ShipmentBuilder()
                .withShipmentId("SHP-2003")
                .withTrackingNumber("ARA-2003DEMO")
                .fromSender(warehouse)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-5", "Coffee Espresso Grinder", 4.8, 35, 25, 30))
                .viaCourier("Aramex", "Aramex Express")
                .withEstimatedCost(125.0)
                .atPickupSlot("2026-12-15 15:00")
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusDays(2))
                .build();
        createdShipments.add(shp2003);
        trackingService.registerShipment(shp2003);
        trackingService.ingestCarrierRawEvent("SHP-2003", "200", "Maadi", "Collected from Nile Store", now.minusDays(2).plusHours(3));
        trackingService.ingestCarrierRawEvent("SHP-2003", "300", "Cairo Hub", "Departed Aramex hub", now.minusDays(1).minusHours(8));
        trackingService.ingestCarrierRawEvent("SHP-2003", "400", "Nasr City", "Out for delivery", now.minusHours(8));
        trackingService.ingestCarrierRawEvent("SHP-2003", "601", "Nasr City", "Delivery attempt failed - recipient unreachable", now.minusHours(3));

        // 6: Old Delivered FedEx shipment (20 days ago) - demonstrates ReturnWindowHandler rejection (>14 days)
        Shipment shp2004 = new ShipmentBuilder()
                .withShipmentId("SHP-2004")
                .withTrackingNumber("FED-2004OLD")
                .fromSender(warehouse)
                .toRecipient(customerHome)
                .withCargo(new Parcel("PCL-DEMO-6", "Winter Jacket", 1.5, 38, 28, 12))
                .viaCourier("FedEx", "FedEx Standard")
                .withEstimatedCost(65.0)
                .atPickupSlot("2026-11-24 11:00")
                .forMerchant(merchant.getUserId())
                .forCustomer(customer.getUserId())
                .createdAt(now.minusDays(22))
                .build();
        createdShipments.add(shp2004);
        trackingService.registerShipment(shp2004);
        trackingService.ingestCarrierRawEvent("SHP-2004", "PU", "CAI-HUB", "Picked up by FedEx", now.minusDays(22).plusHours(2));
        trackingService.ingestCarrierRawEvent("SHP-2004", "IT", "CAI-SORT", "In transit", now.minusDays(21));
        trackingService.ingestCarrierRawEvent("SHP-2004", "OD", "NASR-DEPOT", "Out for delivery", now.minusDays(20).minusHours(5));
        trackingService.ingestCarrierRawEvent("SHP-2004", "DL", "NASR-DEPOT", "Delivered to recipient", now.minusDays(20));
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

    public Address updateAddress(String addressId, String label, String contactName,
                                 String phone, String street, String city, String country) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");
        return authService.updateAddress(user.getUserId(), addressId, label, contactName, phone, street, city, country);
    }

    public boolean deleteAddress(String addressId) {
        User user = authService.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user logged in.");
        return authService.deleteAddress(user.getUserId(), addressId);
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
        User currentUser = authService.getCurrentUser();
        ShipmentBuilder builder = new ShipmentBuilder()
                .fromSender(sender)
                .toRecipient(recipient)
                .withCargo(cargo)
                .viaCourier(courierName, serviceName)
                .withEstimatedCost(estimatedCost)
                .atPickupSlot(pickupSlot)
                .withInsurance(insured)
                .withFragileHandling(fragile)
                .withCashOnDelivery(cod);

        if (currentUser != null && currentUser.getRole() == Role.MERCHANT) {
            builder.forMerchant(currentUser.getUserId());
        }
        Shipment shipment = builder.build();

        // Enforce Role Protection Proxy
        getProtectedService().bookShipment(shipment.getShipmentId());

        createdShipments.add(shipment);
        trackingService.registerShipment(shipment);

        // Automatically enqueue pickup request
        String pickupId = "PCK-" + (1001 + createdShipments.size());

        PickupRequest pickupRequest = new PickupRequest(
                pickupId,
                shipment.getShipmentId(),
                shipment.getSenderAddress(),
                shipment.getRecipientAddress(),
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
        String result = getProtectedService().confirmPickup(pickupId, actor);

        // Sync confirmed outbound pickup with Tracking & State pattern
        PickupRequest pickup = dispatchInvoker.findById(pickupId);
        try {
            Shipment shipment = trackingService.findShipment(pickup.getShipmentId());
            if (shipment.getStatus() == ShipmentStatus.CREATED) {
                String city = (pickup.getOriginAddress() != null) ? pickup.getOriginAddress().getCity() : "Origin";
                trackingService.updateShipmentStatus(
                        shipment.getShipmentId(),
                        ShipmentStatus.PICKED_UP,
                        city,
                        "Pickup " + pickupId + " confirmed by " + actor
                );
            }
        } catch (IllegalArgumentException ignored) {
            // Demo pickups without a matching Shipment record do not block dispatch confirmation
        }
        return result;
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

    // --- Tracking & Customer Notification Operations (Adapter + State + Observer) ---

    public Shipment trackShipment(String idOrTrackingNumber) {
        return trackingService.findShipment(idOrTrackingNumber);
    }

    public List<Shipment> getAllTrackedShipments() {
        return trackingService.getAllTrackedShipments();
    }

    public List<TrackingEvent> getTrackingTimeline(String idOrTrackingNumber) {
        return trackingService.getTrackingTimeline(idOrTrackingNumber);
    }

    public List<TrackingEvent> getDeliveryExceptions(String idOrTrackingNumber) {
        return trackingService.getDeliveryExceptions(idOrTrackingNumber);
    }

    public TrackingEvent updateShipmentStatus(
            String idOrTrackingNumber,
            ShipmentStatus newStatus,
            String location,
            String description,
            boolean isException
    ) {
        User user = authService.getCurrentUser();
        if (user == null || (user.getRole() != Role.DISPATCHER
                && user.getRole() != Role.ADMIN
                && user.getRole() != Role.MERCHANT)) {
            throw new SecurityException("Access denied: Only Dispatchers, Merchants, or Admins can update shipment status.");
        }
        return trackingService.updateShipmentStatus(
                idOrTrackingNumber, newStatus, location, description, isException, LocalDateTime.now());
    }

    public List<TrackingEvent> syncTrackingWithCourier(String idOrTrackingNumber) {
        return trackingService.syncWithCourierProvider(idOrTrackingNumber);
    }

    public TrackingEvent ingestCarrierTrackingCode(
            String idOrTrackingNumber,
            String carrierCode,
            String location,
            String details
    ) {
        return trackingService.ingestCarrierRawEvent(
                idOrTrackingNumber, carrierCode, location, details, LocalDateTime.now());
    }

    public String getTrackingProviderName(String courierName) {
        return trackingService.resolveProvider(courierName).getProviderName();
    }

    public void registerTrackingObserver(ShipmentObserver observer) {
        trackingService.addObserver(observer);
    }

    public List<CustomerNotification> getCurrentUserNotifications() {
        return trackingService.getNotificationService().getNotificationsForUser(authService.getCurrentUser());
    }

    public List<CustomerNotification> getNotificationsForShipment(String shipmentId) {
        return trackingService.getNotificationService().getNotificationsForShipment(shipmentId);
    }

    public TrackingService getTrackingService() {
        return trackingService;
    }

    // --- Returns & Claims Operations (Chain of Responsibility) ---

    public List<Shipment> getEligibleShipmentsForReturn() {
        return returnClaimService.getEligibleShipmentsForReturn(authService.getCurrentUser());
    }

    public ValidationResult validateReturnEligibility(
            String shipmentIdOrTracking,
            ReturnReason reason,
            String comments
    ) {
        return returnClaimService.validateReturnRequest(
                shipmentIdOrTracking, authService.getCurrentUser(), reason, comments, LocalDateTime.now());
    }

    public ReturnRequest submitReturnRequest(
            String shipmentIdOrTracking,
            ReturnReason reason,
            String comments
    ) {
        return returnClaimService.submitReturn(
                shipmentIdOrTracking, authService.getCurrentUser(), reason, comments);
    }

    public ReturnRequest approveReturnRequest(String returnId, String notes) {
        return returnClaimService.approveReturn(returnId, authService.getCurrentUser(), notes);
    }

    public ReturnRequest rejectReturnRequest(String returnId, String notes) {
        return returnClaimService.rejectReturn(returnId, authService.getCurrentUser(), notes);
    }

    public ReturnRequest completeReturnRequest(String returnId, String notes) {
        return returnClaimService.completeReturn(returnId, authService.getCurrentUser(), notes);
    }

    public List<ReturnRequest> getVisibleReturnRequests() {
        return returnClaimService.getReturnRequestsForUser(authService.getCurrentUser());
    }

    public Claim submitClaim(
            String shipmentIdOrTracking,
            ClaimType claimType,
            String description
    ) {
        // Enforce existing ShipmentServiceProxy claim permission check before validation chain
        Shipment shipment = trackingService.findShipment(shipmentIdOrTracking);
        getProtectedService().fileClaim(shipment.getShipmentId(), claimType + ": " + description);
        return returnClaimService.submitClaim(
                shipment.getShipmentId(), authService.getCurrentUser(), claimType, description);
    }

    public Claim markClaimUnderReview(String claimId) {
        return returnClaimService.markClaimUnderReview(claimId, authService.getCurrentUser());
    }

    public Claim approveClaim(String claimId, String resolutionDetails, double compensationAmount) {
        return returnClaimService.approveClaim(
                claimId, authService.getCurrentUser(), resolutionDetails, compensationAmount);
    }

    public Claim rejectClaim(String claimId, String resolutionDetails) {
        return returnClaimService.rejectClaim(claimId, authService.getCurrentUser(), resolutionDetails);
    }

    public List<Claim> getVisibleClaims() {
        return returnClaimService.getClaimsForUser(authService.getCurrentUser());
    }

    public boolean canCurrentUserReviewReturns() {
        return returnClaimService.canReviewReturns(authService.getCurrentUser());
    }

    public boolean canCurrentUserReviewClaims() {
        return returnClaimService.canReviewClaims(authService.getCurrentUser());
    }

    public ReturnClaimService getReturnClaimService() {
        return returnClaimService;
    }
}