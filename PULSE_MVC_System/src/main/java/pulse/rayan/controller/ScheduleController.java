package pulse.rayan.controller;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.rayan.model.ScheduleSlot;

/**
 * Rayan - Use case: Define / Update Schedule (Doctor).
 * Call path: DefineSchedulePanel.onAddClicked() -> addWindow(...) -> Validator + splitIntoSlots + overlap check
 *            -> ScheduleSlot.insertSlots(...) (one transaction)
 * Example: 09:00-11:00 with 30 minutes creates 4 slots: 09:00, 09:30, 10:00, 10:30.
 */
public class ScheduleController {

    /** Clinic schedule window shared by the screen options and controller validation. */
    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime LAST_START_TIME = LocalTime.of(19, 45);
    public static final LocalTime EARLIEST_END_TIME = LocalTime.of(8, 15);
    public static final LocalTime CLOSING_TIME = LocalTime.of(20, 0);


    /** Step 3: show the doctor's existing schedule. */
    public Result<List<ScheduleSlot>> loadMySchedule() {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            return Result.ok(ScheduleSlot.findByDoctor(SessionContext.userId()), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Steps 4-9: a NEW availability window. Checks date (today..1 year), times (end after start, not already past),
     * that the window divides evenly into slots, and no overlap with the doctor's other slots (alternate 2).
     */
    public Result<Integer> addWindow(LocalDate dateInput, LocalTime start, LocalTime end, String durationText, boolean available) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        LocalDate date = checkDateAndTimes(dateInput, start, end, errors);
        Integer duration = Validator.requireWholeNumber(durationText, "duration", "Slot duration", 10, 240, errors);
        int durationMinutes = duration == null ? 0 : duration;
        List<LocalTime[]> slots = new ArrayList<>();
        if (errors.isEmpty()) {
            slots = splitIntoSlots(start, end, durationMinutes);
            if (slots.isEmpty()) {
                errors.put("end", "The window must divide evenly into " + durationMinutes + "-minute slots.");
            }
        }
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            if (ScheduleSlot.hasOverlap(SessionContext.userId(), date, start, end, 0)) {
                return Result.fail("This time conflicts with your existing schedule. Please choose another time.");
            }
            ScheduleSlot.insertSlots(SessionContext.userId(), date, slots, available ? "AVAILABLE" : "UNAVAILABLE");
            return Result.ok(slots.size(), "Schedule updated successfully: " + slots.size() + " slot(s) created on " + date + ".");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Alternate path "select existing schedule": change one slot that is not booked. */
    public Result<Void> updateSlot(long slotId, LocalDate dateInput, LocalTime start, LocalTime end, boolean available) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (slotId <= 0) return Result.fail("Select a slot in your schedule first.");
        Map<String, String> errors = new LinkedHashMap<>();
        LocalDate date = checkDateAndTimes(dateInput, start, end, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            ScheduleSlot slot = ScheduleSlot.findById(slotId);
            if (slot == null || slot.getDoctorId() != SessionContext.userId()) return Result.fail("This slot is not yours.");
            if ("BOOKED".equals(slot.getStatus())) return Result.fail("A booked slot cannot be changed. The patient's appointment stays as it is.");
            if (ScheduleSlot.hasOverlap(SessionContext.userId(), date, start, end, slotId)) {
                return Result.fail("This time conflicts with your existing schedule. Please choose another time.");
            }
            if (ScheduleSlot.updateSlot(slotId, date, start, end, available ? "AVAILABLE" : "UNAVAILABLE") == 0) {
                return Result.fail("The slot was booked meanwhile, so it was not changed.");
            }
            return Result.ok(null, "Schedule updated successfully.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Removes a slot that is not booked and has no appointment history. */
    public Result<Void> deleteSlot(long slotId) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (slotId <= 0) return Result.fail("Select a slot in your schedule first.");
        try {
            ScheduleSlot slot = ScheduleSlot.findById(slotId);
            if (slot == null || slot.getDoctorId() != SessionContext.userId()) return Result.fail("This slot is not yours.");
            if ("BOOKED".equals(slot.getStatus())) return Result.fail("A booked slot cannot be deleted.");
            if (ScheduleSlot.deleteSlot(slotId) == 0) {
                return Result.fail("This slot has appointment history, so it was kept. Mark it Unavailable instead.");
            }
            return Result.ok(null, "Slot deleted.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Splits start..end into equal slots of durationMinutes. Returns an EMPTY list when the window
     * does not divide evenly or is shorter than one slot. Pure Java, tested in ValidatorTest.
     */
    public static List<LocalTime[]> splitIntoSlots(LocalTime start, LocalTime end, int durationMinutes) {
        List<LocalTime[]> slots = new ArrayList<>();
        if (start == null || end == null || durationMinutes <= 0 || !end.isAfter(start)) return slots;
        long total = Duration.between(start, end).toMinutes();
        if (total < durationMinutes || total % durationMinutes != 0) return slots;
        for (LocalTime cursor = start; cursor.isBefore(end); cursor = cursor.plusMinutes(durationMinutes)) {
            slots.add(new LocalTime[] { cursor, cursor.plusMinutes(durationMinutes) });
        }
        return slots;
    }

    /** A doctor may publish slots only inside the clinic's 08:00–20:00 operating window. */
    public static boolean isWithinClinicHours(LocalTime start, LocalTime end) {
        return start != null && end != null
                && !start.isBefore(OPENING_TIME) && !start.isAfter(LAST_START_TIME)
                && !end.isBefore(EARLIEST_END_TIME) && !end.isAfter(CLOSING_TIME)
                && end.isAfter(start);
    }

    private LocalDate checkDateAndTimes(LocalDate dateInput, LocalTime start, LocalTime end, Map<String, String> errors) {
        LocalDate date = Validator.requireTodayOrFuture(dateInput, "date", "Schedule date", errors);
        boolean timesOk = Validator.requireTimeRange(start, end, "start", "end", errors);
        if (start != null && (start.isBefore(OPENING_TIME) || start.isAfter(LAST_START_TIME))) {
            errors.put("start", "Start time must be between 08:00 and 19:45.");
        }
        if (end != null && (end.isBefore(EARLIEST_END_TIME) || end.isAfter(CLOSING_TIME))) {
            errors.put("end", "End time must be after the start and no later than 20:00.");
        }
        timesOk = timesOk && isWithinClinicHours(start, end);
        if (date != null && timesOk && LocalDateTime.of(date, start).isBefore(LocalDateTime.now())) {
            errors.put("start", "This start time has already passed today.");
        }
        return date;
    }
}
