package shipments;

import auth.Address;

public class ShipmentDemoRunner {
    public static void main(String[] args) {
        System.out.println("=== Cartage: Shipment Creation (Composite & Builder) Demo ===\n");

        Parcel laptop = new Parcel("PCL-101", "Dell XPS Laptop", 2.4, 40, 30, 8);
        Parcel monitor = new Parcel("PCL-102", "27-inch Monitor", 5.6, 65, 45, 15);
        Parcel cables = new Parcel("PCL-103", "Accessories & Cables", 0.8, 20, 15, 10);

        ParcelBundle officeBundle = new ParcelBundle("BND-501", "Workstation Setup Bundle");
        officeBundle.add(laptop);
        officeBundle.add(monitor);
        officeBundle.add(cables);

        System.out.println("--- [Test 1] Composite Hierarchy & Aggregated Weight ---");
        System.out.println(officeBundle.getSummary(""));
        System.out.printf("Aggregated Weight: %.2f kg | Aggregated Volume: %.0f cm3%n%n",
                officeBundle.getWeightKg(), officeBundle.getVolumeCm3());

      Address sender = new Address("ADDR-101", "Maadi Warehouse", "Ahmed Hassan", "01001234567", "14 Road 9, Maadi", "Cairo", "Egypt");
        Address recipient = new Address("ADDR-201", "Dokki Client", "Sara Ali", "01119876543", "8 Tahrir St, Dokki", "Giza", "Egypt");
        Shipment shipment = new ShipmentBuilder()
                .fromSender(sender)
                .toRecipient(recipient)
                .withCargo(officeBundle)
                .viaCourier("Aramex", "Express")
                .atPickupSlot("2026-12-21 10:30")
                .withInsurance(true)
                .withFragileHandling(true)
                .build();

        System.out.println("--- [Test 2] Builder Output & Generated Label ---");
        System.out.println(shipment.generateShippingLabel() + "\n");

        System.out.println("--- [Test 3] Builder Validation Check (Missing Cargo) ---");
        try {
            new ShipmentBuilder()
                    .fromSender(sender)
                    .toRecipient(recipient)
                    .build();
        } catch (IllegalStateException ex) {
            System.out.println("Caught expected validation error: " + ex.getMessage());
        }
    }
}