package auth;

public class ShipmentServiceProxy implements ShipmentService {
    private final ShipmentService realService;
    private final User currentUser;

    public ShipmentServiceProxy(ShipmentService realService, User currentUser) {
        this.realService = realService;
        this.currentUser = currentUser;
    }

    private void requireUser() {
        if (currentUser == null) {
            throw new SecurityException("Access denied: No user is logged in.");
        }
    }

    @Override
    public String bookShipment(String shipmentId) {
        requireUser();
        Role role = currentUser.getRole();
        if (role != Role.MERCHANT && role != Role.ADMIN) {
            throw new SecurityException("Access denied for " + role + ": Only Merchants or Admins can book shipments.");
        }
        return realService.bookShipment(shipmentId);
    }

    @Override
    public String cancelPickup(String shipmentId) {
        requireUser();
        Role role = currentUser.getRole();
        if (role != Role.DISPATCHER && role != Role.ADMIN) {
            throw new SecurityException("Access denied for " + role + ": Only Dispatchers or Admins can cancel pickups.");
        }
        return realService.cancelPickup(shipmentId);
    }

    @Override
    public String fileClaim(String shipmentId, String reason) {
        requireUser();
        Role role = currentUser.getRole();
        if (role != Role.CUSTOMER && role != Role.MERCHANT && role != Role.ADMIN) {
            throw new SecurityException("Access denied for " + role + ": Not permitted to file claims.");
        }
        return realService.fileClaim(shipmentId, reason);
    }

    @Override
    public String updateCourierCatalog(String courierName, boolean active) {
        requireUser();
        if (currentUser.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied for " + currentUser.getRole() + ": Only Admins can modify courier catalogs.");
        }
        return realService.updateCourierCatalog(courierName, active);
    }
}