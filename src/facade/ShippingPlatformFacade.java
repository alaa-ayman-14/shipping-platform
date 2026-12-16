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

public class ShippingPlatformFacade {
    private final AuthService authService;
    private final DispatchInvoker dispatchInvoker;
    private final ShipmentService realShipmentService;
    private final List<Shipment> createdShipments = new ArrayList<>();

    public ShippingPlatformFacade() {
        this.authService = new AuthService();
        this.dispatchInvoker = new DispatchInvoker();
        this.realShipmentService = new RealShipmentService(dispatchInvoker);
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

    public Shipment createShipment(Address sender, Address recipient, ShipmentComponent cargo,
                                   String courier, String serviceTier, String pickupSlot,
                                   boolean insured, boolean fragile, boolean cod) {
        Shipment shipment = new ShipmentBuilder()
                .fromSender(sender)
                .toRecipient(recipient)
                .withCargo(cargo)
                .viaCourier(courier, serviceTier)
                .atPickupSlot(pickupSlot)
                .withInsurance(insured)
                .withFragileHandling(fragile)
                .withCashOnDelivery(cod)
                .build();

        // 1. Enforce Role Protection Proxy before finalizing booking
        getProtectedService().bookShipment(shipment.getShipmentId());
        createdShipments.add(shipment);

        // 2. Automatically enqueue a corresponding PickupRequest into DispatchInvoker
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
}