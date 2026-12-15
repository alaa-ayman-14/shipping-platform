package dispatch;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ScheduleValidationHandler extends ValidationHandler {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final LocalTime SHIFT_START = LocalTime.of(9, 0);
    private static final LocalTime SHIFT_END = LocalTime.of(18, 0);

    @Override
    protected void check(PickupRequest request) {
        String slot = request.getScheduledSlot();
        if (slot == null || slot.trim().isEmpty()) {
            throw new IllegalArgumentException("Validation Failed: Pickup date/time slot is required.");
        }

        try {
            LocalDateTime parsed = LocalDateTime.parse(slot.trim(), FORMATTER);
            LocalTime time = parsed.toLocalTime();
            if (time.isBefore(SHIFT_START) || time.isAfter(SHIFT_END)) {
                throw new IllegalArgumentException(
                        "Validation Failed: Pickup time (" + time + ") must be within working hours (09:00 - 18:00).");
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Validation Failed: Invalid date/time format. Use 'YYYY-MM-DD HH:mm' (e.g., 2026-12-20 14:30).");
        }
    }
}