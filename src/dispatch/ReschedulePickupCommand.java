package dispatch;

public class ReschedulePickupCommand implements DispatchCommand {
    private final PickupRequest request;
    private final String newSlot;
    private final ValidationHandler validator;

    private String previousSlot;
    private PickupStatus previousStatus;

    public ReschedulePickupCommand(PickupRequest request, String newSlot, ValidationHandler validator) {
        this.request = request;
        this.newSlot = newSlot;
        this.validator = validator;
    }

    @Override
    public void execute() {
        if (request.getStatus() == PickupStatus.CANCELLED) {
            throw new IllegalStateException("Cannot reschedule a cancelled pickup (" + request.getPickupId() + ").");
        }
        this.previousSlot = request.getScheduledSlot();
        this.previousStatus = request.getStatus();

        request.setScheduledSlot(newSlot);
        try {
            validator.validate(request);
            request.setStatus(PickupStatus.RESCHEDULED);
        } catch (RuntimeException ex) {
            // Rollback if validation fails so invalid input never persists
            request.setScheduledSlot(previousSlot);
            throw ex;
        }
    }

    @Override
    public void undo() {
        if (previousSlot != null && previousStatus != null) {
            request.setScheduledSlot(previousSlot);
            request.setStatus(previousStatus);
        }
    }

    @Override
    public String getAuditEntry() {
        return "RESCHEDULE pickup " + request.getPickupId()
                + " from [" + previousSlot + "] to [" + newSlot + "]";
    }
}