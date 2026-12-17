package auth;

import java.util.*;

public class AuthService {
    private final Map<String, User> usersByEmail = new HashMap<>();
    private final Map<String, List<Address>> addressBooks = new HashMap<>();
    private User currentUser;

    public AuthService() {
        seedDemoData();
    }

    private void seedDemoData() {
        User merchant = register("Nile Store", "merchant@ship.com", "1234", Role.MERCHANT);
        register("Cairo Dispatch", "dispatcher@ship.com", "1234", Role.DISPATCHER);
        User customer = register("Omar Hassan", "customer@ship.com", "1234", Role.CUSTOMER);
        register("System Admin", "admin@ship.com", "1234", Role.ADMIN);

        addAddress(merchant.getUserId(), new Address(
                "ADDR-101", "Maadi Warehouse", "Nile Store", "0100000001",
                "14 Road 9, Maadi", "Cairo", "Egypt"));
        addAddress(customer.getUserId(), new Address(
                "ADDR-201", "Home", "Omar Hassan", "0100000002",
                "22 Abbas El-Akkad, Nasr City", "Cairo", "Egypt"));
    }

    public User register(String name, String email, String password, Role role) {
        String normalizedEmail = email.trim().toLowerCase();
        if (usersByEmail.containsKey(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        String id = "USR-" + (usersByEmail.size() + 1);
        User user = new User(id, name, normalizedEmail, password, role);
        usersByEmail.put(normalizedEmail, user);
        addressBooks.put(id, new ArrayList<>());
        return user;
    }

    public User login(String email, String password) {
        User user = usersByEmail.get(email.trim().toLowerCase());
        if (user != null && user.getPassword().equals(password)) {
            this.currentUser = user;
            return user;
        }
        return null;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public User getUserByEmail(String email) {
        if (email == null) return null;
        return usersByEmail.get(email.trim().toLowerCase());
    }

    public List<Address> getUserAddresses(String userId) {
        return Collections.unmodifiableList(addressBooks.getOrDefault(userId, List.of()));
    }

    public void addAddress(String userId, Address address) {
        addressBooks.computeIfAbsent(userId, k -> new ArrayList<>()).add(address);
    }

    public Address cloneAddress(String userId, String addressId) {
        List<Address> list = addressBooks.getOrDefault(userId, List.of());
        for (Address addr : list) {
            if (addr.getAddressId().equals(addressId)) {
                Address copy = addr.clone();
                list.add(copy);
                return copy;
            }
        }
        throw new IllegalArgumentException("Address not found: " + addressId);
    }

    public Address updateAddress(String userId, String addressId, String label, String contactName,
                                 String phone, String street, String city, String country) {
        List<Address> list = addressBooks.getOrDefault(userId, List.of());
        for (Address addr : list) {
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

    public boolean deleteAddress(String userId, String addressId) {
        List<Address> list = addressBooks.get(userId);
        if (list == null) {
            return false;
        }
        return list.removeIf(addr -> addr.getAddressId().equals(addressId));
    }
}