package dispatch;

import auth.Address;
import java.util.Set;

public class AddressValidationHandler extends ValidationHandler {
    private static final Set<String> SUPPORTED_CITIES = Set.of("cairo", "giza", "alexandria");

    @Override
    protected void check(PickupRequest request) {
        Address address = request.getOriginAddress();
        if (address == null) {
            throw new IllegalArgumentException("Validation Failed: Pickup address is missing.");
        }
        if (address.getStreet() == null || address.getStreet().trim().isEmpty()) {
            throw new IllegalArgumentException("Validation Failed: Street address cannot be empty.");
        }
        if (address.getCity() == null || !SUPPORTED_CITIES.contains(address.getCity().trim().toLowerCase())) {
            throw new IllegalArgumentException(
                    "Validation Failed: City '" + address.getCity() + "' is outside supported dispatch zones (Cairo, Giza, Alexandria).");
        }
    }
}