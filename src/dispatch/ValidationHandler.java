package dispatch;

public abstract class ValidationHandler {
    private ValidationHandler nextHandler;

    public ValidationHandler setNext(ValidationHandler nextHandler) {
        this.nextHandler = nextHandler;
        return nextHandler;
    }

    public final void validate(PickupRequest request) {
        check(request);
        if (nextHandler != null) {
            nextHandler.validate(request);
        }
    }

    protected abstract void check(PickupRequest request);


    public static ValidationHandler buildDefaultChain() {
        ValidationHandler addressCheck = new AddressValidationHandler();
        ValidationHandler capacityCheck = new CapacityValidationHandler(50.0);
        ValidationHandler scheduleCheck = new ScheduleValidationHandler();

        addressCheck.setNext(capacityCheck).setNext(scheduleCheck);
        return addressCheck;
    }
}