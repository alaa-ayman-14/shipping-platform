package dispatch;

public class DispatchDemoRunner {
    public static void main(String[] args) {
        DispatchInvoker invoker = new DispatchInvoker();
        String dispatcher = "Cairo Dispatch";

        System.out.println("=== INITIAL PICKUP QUEUE ===");
        invoker.getPickups().forEach(System.out::println);

        // Test 1: Chain of Responsibility - Address Validation Failure
        System.out.println("\n--- Test 1: Confirm PCK-1004 (Unsupported City: Aswan) ---");
        try {
            invoker.confirmPickup("PCK-1004", dispatcher);
        } catch (Exception e) {
            System.out.println("Blocked as expected -> " + e.getMessage());
        }

        // Test 2: Chain of Responsibility - Capacity Validation Failure
        System.out.println("\n--- Test 2: Confirm PCK-1003 (Overweight: 65.0 kg) ---");
        try {
            invoker.confirmPickup("PCK-1003", dispatcher);
        } catch (Exception e) {
            System.out.println("Blocked as expected -> " + e.getMessage());
        }

        // Test 3: Chain of Responsibility - Schedule Validation Failure
        System.out.println("\n--- Test 3: Reschedule PCK-1001 to After-Hours (22:30) ---");
        try {
            invoker.reschedulePickup("PCK-1001", "2026-12-20 22:30", dispatcher);
        } catch (Exception e) {
            System.out.println("Blocked as expected -> " + e.getMessage());
        }

        // Test 4: Valid Command Executions (Confirm + Reschedule + Cancel)
        System.out.println("\n--- Test 4: Valid Confirm & Reschedule ---");
        invoker.confirmPickup("PCK-1001", dispatcher);
        invoker.reschedulePickup("PCK-1001", "2026-12-21 10:30", dispatcher);
        invoker.cancelPickup("PCK-1002", dispatcher);
        System.out.println("PCK-1001 now -> " + invoker.findById("PCK-1001"));
        System.out.println("PCK-1002 now -> " + invoker.findById("PCK-1002"));

        // Test 5: Undo Last Two Actions
        System.out.println("\n--- Test 5: Undo Last 2 Actions ---");
        invoker.undoLastAction(dispatcher); // Undoes Cancel on PCK-1002
        invoker.undoLastAction(dispatcher); // Undoes Reschedule on PCK-1001
        System.out.println("PCK-1001 after undo -> " + invoker.findById("PCK-1001"));
        System.out.println("PCK-1002 after undo -> " + invoker.findById("PCK-1002"));

        System.out.println("\n=== AUDIT / COMMAND HISTORY ===");
        invoker.getAuditLog().forEach(System.out::println);
    }
}