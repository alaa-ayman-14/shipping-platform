package facade;

import auth.*;
import java.util.List;
import java.util.UUID;

public class ShippingPlatformFacade {
    private final AuthService authService;
    private final ShipmentService realShipmentService;

    public ShippingPlatformFacade() {
        this.authService = new AuthService();
        this.realShipmentService = new RealShipmentService();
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
}