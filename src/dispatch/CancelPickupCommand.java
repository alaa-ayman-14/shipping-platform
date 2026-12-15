package dispatch;

public class CancelPickupCommand implements DispatchCommand {
    private final PickupRequest request;
    private PickupStatus previousStatus;

    public CancelPickupCommand(PickupRequest request) {
        this.request = request;
    }

    @Override
    public void execute() {
        if (request.getStatus() == PickupStatus.CANCELLED) {
            throw new IllegalStateException("Pickup " + request.getPickupId() + " is already cancelled.");
        }
        this.previousStatus = request.getStatus();
        request.setStatus(PickupStatus.CANCELLED);
    }

    @Override
    public void undo() {
        if (previousStatus != null) {
            request.setStatus(previousStatus);
        }
    }

    @Override
    public String getAuditEntry() {
        return "CANCEL pickup " + request.getPickupId() + " (Shipment " + request.getShipmentId() + ")";
    }
}