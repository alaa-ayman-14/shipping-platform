package dispatch;

import auth.Address;
import java.util.Set;

public class AddressValidationHandler extends ValidationHandler {
    private static final Set<String> SUPPORTED_CITIES = Set.of("cairo", "giza", "alexandria");

    @Override
    protected void check(PickupRequest request) {
        validateAddress(request.getOriginAddress(), "Sender (Pickup)");

        if (request.getDestinationAddress() != null) {
            validateAddress(request.getDestinationAddress(), "Receiver (Destination)");
        }
    }

    private void validateAddress(Address addr, String roleLabel) {
        if (addr == null) {
            throw new IllegalArgumentException("Validation Failed: " + roleLabel + " address is missing.");
        }
        if (addr.getStreet() == null || addr.getStreet().trim().isEmpty()) {
            throw new IllegalArgumentException("Validation Failed: " + roleLabel + " street address cannot be empty.");
        }
        if (addr.getCity() == null || !SUPPORTED_CITIES.contains(addr.getCity().trim().toLowerCase())) {
            throw new IllegalArgumentException(
                    "Validation Failed: " + roleLabel + " city '" + addr.getCity()
                            + "' is outside supported zones (Cairo, Giza, Alexandria).");
        }
    }
}