package dispatch;

import auth.Address;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DispatchInvoker {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final List<PickupRequest> pickups = new ArrayList<>();
    private final Stack<DispatchCommand> undoStack = new Stack<>();
    private final List<String> auditLog = new ArrayList<>();
    private final ValidationHandler validationChain;

    public DispatchInvoker() {
        this.validationChain = ValidationHandler.buildDefaultChain();
        seedDemoPickups();
    }

    private void seedDemoPickups() {
        // 1. Valid pickup ready to confirm
        pickups.add(new PickupRequest(
                "PCK-1001", "SHP-1001",
                new Address("ADDR-101", "Maadi Warehouse", "Nile Store", "0100000001",
                        "14 Road 9, Maadi", "Cairo", "Egypt"),
                12.5, "2026-12-20 11:00"
        ));

        // 2. Valid pickup in Giza
        pickups.add(new PickupRequest(
                "PCK-1002", "SHP-1002",
                new Address("ADDR-102", "Dokki Branch", "Nile Store", "0100000003",
                        "8 Tahrir St, Dokki", "Giza", "Egypt"),
                28.0, "2026-12-20 14:30"
        ));

        // 3. Overweight pickup (65 kg > 50 kg limit) to test CapacityValidationHandler
        pickups.add(new PickupRequest(
                "PCK-1003", "SHP-1003",
                new Address("ADDR-103", "Smouha Hub", "Alex Tech", "0100000004",
                        "45 Fawzy Moaz St", "Alexandria", "Egypt"),
                65.0, "2026-12-20 15:00"
        ));

        // 4. Unsupported city (Aswan) to test AddressValidationHandler
        pickups.add(new PickupRequest(
                "PCK-1004", "SHP-1004",
                new Address("ADDR-104", "South Depot", "Aswan Crafts", "0100000005",
                        "10 Corniche El Nil", "Aswan", "Egypt"),
                8.0, "2026-12-20 10:00"
        ));
    }

    public void addPickup(PickupRequest request) {
        pickups.add(request);
    }

    public List<PickupRequest> getPickups() {
        return Collections.unmodifiableList(pickups);
    }

    public List<String> getAuditLog() {
        return Collections.unmodifiableList(auditLog);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public PickupRequest findById(String pickupId) {
        return pickups.stream()
                .filter(p -> p.getPickupId().equalsIgnoreCase(pickupId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Pickup not found: " + pickupId));
    }

    public void confirmPickup(String pickupId, String actorName) {
        PickupRequest req = findById(pickupId);
        executeCommand(new ConfirmPickupCommand(req, validationChain), actorName);
    }

    public void reschedulePickup(String pickupId, String newSlot, String actorName) {
        PickupRequest req = findById(pickupId);
        executeCommand(new ReschedulePickupCommand(req, newSlot, validationChain), actorName);
    }

    public void cancelPickup(String pickupId, String actorName) {
        PickupRequest req = findById(pickupId);
        executeCommand(new CancelPickupCommand(req), actorName);
    }

    private void executeCommand(DispatchCommand command, String actorName) {
        command.execute();
        undoStack.push(command);
        String timestamp = LocalTime.now().format(TIME_FMT);
        auditLog.add("[" + timestamp + "] [" + actorName + "] EXECUTED: " + command.getAuditEntry());
    }

    public void undoLastAction(String actorName) {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("Nothing to undo.");
        }
        DispatchCommand lastCommand = undoStack.pop();
        lastCommand.undo();
        String timestamp = LocalTime.now().format(TIME_FMT);
        auditLog.add("[" + timestamp + "] [" + actorName + "] UNDONE:   " + lastCommand.getAuditEntry());
    }
}