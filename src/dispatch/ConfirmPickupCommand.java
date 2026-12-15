package dispatch;

public class ConfirmPickupCommand implements DispatchCommand {
    private final PickupRequest request;
    private final ValidationHandler validator;
    private PickupStatus previousStatus;

    public ConfirmPickupCommand(PickupRequest request, ValidationHandler validator) {
        this.request = request;
        this.validator = validator;
    }

    @Override
    public void execute() {
        if (request.getStatus() == PickupStatus.CANCELLED) {
            throw new IllegalStateException("Cannot confirm a cancelled pickup (" + request.getPickupId() + ").");
        }
        // Run Chain of Responsibility before changing state
        validator.validate(request);

        this.previousStatus = request.getStatus();
        request.setStatus(PickupStatus.CONFIRMED);
    }

    @Override
    public void undo() {
        if (previousStatus != null) {
            request.setStatus(previousStatus);
        }
    }

    @Override
    public String getAuditEntry() {
        return "CONFIRM pickup " + request.getPickupId() + " (Shipment " + request.getShipmentId() + ")";
    }
}