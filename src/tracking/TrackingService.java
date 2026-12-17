package tracking;

import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.adapter.*;
import tracking.observer.CustomerNotificationService;
import tracking.observer.DeliveryExceptionMonitor;
import tracking.observer.ShipmentObserver;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Central tracking service coordinating the State, Adapter, and Observer patterns:
 * <ul>
 *     <li>Delegates carrier payload translation strictly to {@link TrackingProvider} adapters.</li>
 *     <li>Applies status changes through {@link Shipment#transitionTo(ShipmentStatus, TrackingEvent)} (State pattern).</li>
 *     <li>Synchronizes chronological {@link TrackingEvent} history with shipment state.</li>
 *     <li>Attaches {@link ShipmentObserver}s (including {@link CustomerNotificationService} and
 *         {@link DeliveryExceptionMonitor}) automatically to tracked shipments.</li>
 * </ul>
 */
public class TrackingService {
    private final Map<String, Shipment> shipmentsById = new LinkedHashMap<>();
    private final Map<String, Shipment> shipmentsByTracking = new LinkedHashMap<>();
    private final Map<String, List<TrackingEvent>> timelinesByShipmentId = new HashMap<>();

    private final List<TrackingProvider> providers = new ArrayList<>();
    private final List<ShipmentObserver> globalObservers = new ArrayList<>();

    private final CustomerNotificationService notificationService;
    private final DeliveryExceptionMonitor exceptionMonitor;

    public TrackingService() {
        this(new CustomerNotificationService(), new DeliveryExceptionMonitor());
    }

    public TrackingService(
            CustomerNotificationService notificationService,
            DeliveryExceptionMonitor exceptionMonitor
    ) {
        this.notificationService = notificationService;
        this.exceptionMonitor = exceptionMonitor;

        // Register default courier adapters (specific before generic fallback)
        providers.add(new FedExTrackingAdapter());
        providers.add(new DhlTrackingAdapter());
        providers.add(new AramexTrackingAdapter());
        providers.add(new GenericCourierTrackingAdapter());

        // Register default observers
        addObserver(notificationService);
        addObserver(exceptionMonitor);
    }

    public void addTrackingProvider(TrackingProvider provider) {
        if (provider != null) {
            providers.add(0, provider);
        }
    }

    /**
     * Registers an additional observer on all current and future shipments
     * without modifying {@link Shipment}'s core code.
     */
    public void addObserver(ShipmentObserver observer) {
        if (observer != null && !globalObservers.contains(observer)) {
            globalObservers.add(observer);
            for (Shipment shipment : shipmentsById.values()) {
                shipment.addObserver(observer);
            }
        }
    }

    public void registerShipment(Shipment shipment) {
        if (shipment == null) {
            throw new IllegalArgumentException("Shipment cannot be null.");
        }
        shipmentsById.put(shipment.getShipmentId().toUpperCase(), shipment);
        shipmentsByTracking.put(shipment.getTrackingNumber().toUpperCase(), shipment);

        for (ShipmentObserver observer : globalObservers) {
            shipment.addObserver(observer);
        }

        timelinesByShipmentId.computeIfAbsent(shipment.getShipmentId().toUpperCase(), k -> {
            List<TrackingEvent> list = new ArrayList<>();
            String originCity = (shipment.getSenderAddress() != null)
                    ? shipment.getSenderAddress().getCity() : "Origin Warehouse";
            list.add(new TrackingEvent(
                    shipment.getShipmentId(),
                    shipment.getTrackingNumber(),
                    shipment.getCourierName(),
                    shipment.getStatus(),
                    originCity,
                    "Shipment created and label generated via " + shipment.getCourierName() + " (" + shipment.getServiceTier() + ")",
                    shipment.getCreatedAt(),
                    false,
                    null,
                    "CREATED"
            ));
            return list;
        });
    }

    public Shipment findShipment(String idOrTrackingNumber) {
        if (idOrTrackingNumber == null || idOrTrackingNumber.isBlank()) {
            throw new IllegalArgumentException("Please enter a Shipment ID or Tracking Number.");
        }
        String key = idOrTrackingNumber.trim().toUpperCase();
        Shipment match = shipmentsById.get(key);
        if (match == null) {
            match = shipmentsByTracking.get(key);
        }
        if (match == null) {
            throw new IllegalArgumentException("No shipment found for ID or tracking number: " + idOrTrackingNumber.trim());
        }
        return match;
    }

    public List<Shipment> getAllTrackedShipments() {
        return Collections.unmodifiableList(new ArrayList<>(shipmentsById.values()));
    }

    public TrackingProvider resolveProvider(String courierName) {
        for (TrackingProvider provider : providers) {
            if (provider.supportsCourier(courierName)) {
                return provider;
            }
        }
        throw new IllegalStateException("No TrackingProvider registered for courier: " + courierName);
    }

    /**
     * Updates shipment status through the State pattern, records a synchronized TrackingEvent,
     * and notifies registered observers automatically.
     */
    public TrackingEvent updateShipmentStatus(
            String idOrTracking,
            ShipmentStatus newStatus,
            String location,
            String description,
            boolean isException,
            LocalDateTime timestamp
    ) {
        Shipment shipment = findShipment(idOrTracking);
        LocalDateTime eventTime = (timestamp != null) ? timestamp : LocalDateTime.now();
        boolean exceptionFlag = isException
                || newStatus == ShipmentStatus.DELIVERY_FAILED
                || newStatus == ShipmentStatus.RETURNED;

        TrackingEvent event = new TrackingEvent(
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getCourierName(),
                newStatus,
                location,
                description,
                eventTime,
                exceptionFlag,
                exceptionFlag ? description : null,
                newStatus.name()
        );

        // State pattern validates transition and fires Observers upon valid change/exception
        shipment.transitionTo(newStatus, event);
        appendTimelineEvent(shipment, event);
        return event;
    }

    public TrackingEvent updateShipmentStatus(
            String idOrTracking,
            ShipmentStatus newStatus,
            String location,
            String description
    ) {
        return updateShipmentStatus(idOrTracking, newStatus, location, description, false, LocalDateTime.now());
    }

    /**
     * Uses the Adapter pattern to ingest a carrier-native status update (e.g. FedEx "OD", DHL "OH_HOLD", Aramex "500").
     */
    public TrackingEvent ingestCarrierRawEvent(
            String idOrTracking,
            String rawCarrierCode,
            String location,
            String details,
            LocalDateTime timestamp
    ) {
        Shipment shipment = findShipment(idOrTracking);
        TrackingProvider provider = resolveProvider(shipment.getCourierName());
        TrackingEvent adaptedEvent = provider.adaptCarrierUpdate(
                shipment, rawCarrierCode, location, details, timestamp != null ? timestamp : LocalDateTime.now());

        shipment.transitionTo(adaptedEvent.getStatus(), adaptedEvent);
        appendTimelineEvent(shipment, adaptedEvent);
        return adaptedEvent;
    }

    /**
     * Polls the courier's {@link TrackingProvider} adapter and synchronizes any new carrier events
     * with the shipment's state and chronological timeline.
     */
    public List<TrackingEvent> syncWithCourierProvider(String idOrTracking) {
        Shipment shipment = findShipment(idOrTracking);
        TrackingProvider provider = resolveProvider(shipment.getCourierName());
        List<TrackingEvent> carrierEvents = provider.fetchTrackingUpdates(shipment);

        List<TrackingEvent> timeline = timelinesByShipmentId.computeIfAbsent(
                shipment.getShipmentId().toUpperCase(), k -> new ArrayList<>());
        List<TrackingEvent> added = new ArrayList<>();

        for (TrackingEvent candidate : carrierEvents) {
            boolean alreadyRecorded = timeline.stream().anyMatch(existing ->
                    existing.getStatus() == candidate.getStatus()
                            && existing.getDescription().equalsIgnoreCase(candidate.getDescription())
            );
            if (alreadyRecorded) {
                continue;
            }
            if (candidate.getStatus() == shipment.getStatus()
                    || shipment.getState().canTransitionTo(candidate.getStatus())) {
                shipment.transitionTo(candidate.getStatus(), candidate);
                appendTimelineEvent(shipment, candidate);
                added.add(candidate);
            }
        }
        return Collections.unmodifiableList(added);
    }

    public List<TrackingEvent> getTrackingTimeline(String idOrTracking) {
        Shipment shipment = findShipment(idOrTracking);
        List<TrackingEvent> events = timelinesByShipmentId.getOrDefault(
                shipment.getShipmentId().toUpperCase(), List.of());
        List<TrackingEvent> sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparing(TrackingEvent::getTimestamp));
        return Collections.unmodifiableList(sorted);
    }

    public List<TrackingEvent> getDeliveryExceptions(String idOrTracking) {
        List<TrackingEvent> exceptions = new ArrayList<>();
        for (TrackingEvent event : getTrackingTimeline(idOrTracking)) {
            if (event.isExceptionEvent()) {
                exceptions.add(event);
            }
        }
        return Collections.unmodifiableList(exceptions);
    }

    public boolean hasDelayException(String shipmentId) {
        for (TrackingEvent event : getTrackingTimeline(shipmentId)) {
            if (event.isExceptionEvent()) {
                return true;
            }
        }
        return false;
    }

    public CustomerNotificationService getNotificationService() {
        return notificationService;
    }

    public DeliveryExceptionMonitor getExceptionMonitor() {
        return exceptionMonitor;
    }

    private void appendTimelineEvent(Shipment shipment, TrackingEvent event) {
        List<TrackingEvent> list = timelinesByShipmentId.computeIfAbsent(
                shipment.getShipmentId().toUpperCase(), k -> new ArrayList<>());
        list.add(event);
        list.sort(Comparator.comparing(TrackingEvent::getTimestamp));
    }
}
