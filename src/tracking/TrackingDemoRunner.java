package tracking;

import auth.Address;
import shipments.Parcel;
import shipments.Shipment;
import shipments.ShipmentBuilder;
import shipments.ShipmentStatus;
import tracking.adapter.AramexTrackingAdapter;
import tracking.adapter.DhlTrackingAdapter;
import tracking.adapter.FedExTrackingAdapter;
import tracking.adapter.TrackingProvider;
import tracking.observer.ShipmentObserver;
import tracking.observer.ShipmentTrackingUpdate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Runnable demonstration for Tracking & Customer Notifications patterns:
 * Adapter (FedEx / DHL / Aramex), State (shipment lifecycle), and Observer (automatic notifications).
 */
public class TrackingDemoRunner {
    public static void main(String[] args) {
        System.out.println("=== Cartage: Tracking & Customer Notifications Demo (Adapter, State, Observer) ===\n");

        TrackingService trackingService = new TrackingService();

        // Register an additional custom Observer without modifying Shipment
        List<String> customAudit = new ArrayList<>();
        ShipmentObserver customObserver = (ShipmentTrackingUpdate update) ->
                customAudit.add("CustomObserver -> " + update.getShipment().getShipmentId()
                        + ": " + update.getPreviousStatus() + " -> " + update.getNewStatus());
        trackingService.addObserver(customObserver);

        Address sender = new Address("ADDR-101", "Maadi Warehouse", "Nile Store", "0100000001", "14 Road 9", "Cairo", "Egypt");
        Address recipient = new Address("ADDR-201", "Home", "Omar Hassan", "0100000002", "22 Abbas El-Akkad", "Cairo", "Egypt");

        Shipment fedexShipment = new ShipmentBuilder()
                .withShipmentId("SHP-DEMO-FDX")
                .fromSender(sender).toRecipient(recipient)
                .withCargo(new Parcel("PCL-D1", "Laptop", 2.5, 40, 30, 8))
                .viaCourier("FedEx", "FedEx Express")
                .forCustomer("USR-3")
                .build();

        Shipment dhlShipment = new ShipmentBuilder()
                .withShipmentId("SHP-DEMO-DHL")
                .fromSender(sender).toRecipient(recipient)
                .withCargo(new Parcel("PCL-D2", "Camera", 1.2, 25, 20, 15))
                .viaCourier("DHL Express", "DHL Express")
                .forCustomer("USR-3")
                .build();

        trackingService.registerShipment(fedexShipment);
        trackingService.registerShipment(dhlShipment);

        // 1. Adapter Pattern Demo: different carrier formats -> unified TrackingEvent
        System.out.println("--- [1] Adapter Pattern: Carrier Format Translation ---");
        TrackingProvider fdxProvider = new FedExTrackingAdapter();
        TrackingProvider dhlProvider = new DhlTrackingAdapter();
        TrackingProvider arxProvider = new AramexTrackingAdapter();
        System.out.println("Providers loaded: " + fdxProvider.getProviderName() + ", "
                + dhlProvider.getProviderName() + ", " + arxProvider.getProviderName());

        TrackingEvent fdxPickup = trackingService.ingestCarrierRawEvent(
                fedexShipment.getTrackingNumber(), "PU", "CAI-HUB", "FedEx courier pickup scan", LocalDateTime.now());
        TrackingEvent dhlPickup = trackingService.ingestCarrierRawEvent(
                dhlShipment.getTrackingNumber(), "PU_DONE", "CAIRO_GATEWAY", "DHL driver collected parcel", LocalDateTime.now());
        System.out.println("Unified FedEx Event : " + fdxPickup);
        System.out.println("Unified DHL Event   : " + dhlPickup);

        // 2. State Pattern Demo: valid progression + invalid transition guard
        System.out.println("\n--- [2] State Pattern: Valid Lifecycle & Invalid Transition Block ---");
        trackingService.ingestCarrierRawEvent(fedexShipment.getShipmentId(), "IT", "CAI-SORT", "At Cairo sort center", LocalDateTime.now().plusHours(2));
        trackingService.ingestCarrierRawEvent(fedexShipment.getShipmentId(), "OD", "NASR-HUB", "Out for delivery", LocalDateTime.now().plusHours(5));
        trackingService.ingestCarrierRawEvent(fedexShipment.getShipmentId(), "DL", "NASR-HUB", "Delivered to Omar Hassan", LocalDateTime.now().plusHours(7));
        System.out.println("Final FedEx status: " + fedexShipment.getStatus());

        try {
            trackingService.updateShipmentStatus(fedexShipment.getShipmentId(), ShipmentStatus.IN_TRANSIT, "Hub", "Invalid revert");
        } catch (IllegalStateException ex) {
            System.out.println("Blocked invalid transition as expected: " + ex.getMessage());
        }

        // 3. Observer Pattern Demo
        System.out.println("\n--- [3] Observer Pattern: Customer Notifications & Custom Observer ---");
        trackingService.getNotificationService().getNotificationsForShipment(fedexShipment.getShipmentId())
                .forEach(System.out::println);
        System.out.println("Custom observer invocations: " + customAudit.size());
        customAudit.forEach(System.out::println);

        // 4. Chronological Timeline
        System.out.println("\n--- [4] Chronological Tracking Timeline (" + fedexShipment.getShipmentId() + ") ---");
        trackingService.getTrackingTimeline(fedexShipment.getTrackingNumber()).forEach(System.out::println);
    }
}
