package pulse.controller;

import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.ScheduleSlot;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.DoctorRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Validates date/time ranges and delegates schedule persistence to the repository. */
public final class ScheduleController {
    private final DoctorRepository doctors;
    public ScheduleController() { this(new DoctorRepository()); }
    public ScheduleController(DoctorRepository doctors) { this.doctors=doctors; }

    public List<ScheduleSlot> list(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        return doctors.schedules(user.id(), false);
    }

    public int add(UserAccount user, String dateInput, String startInput, String endInput,
                   String durationInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        ScheduleWindow window = validateWindow(dateInput, startInput, endInput, durationInput);
        return doctors.addScheduleWindow(user.id(), window.date, window.start, window.end, window.slotMinutes);
    }

    public int split(UserAccount user, String scheduleIdInput, String dateInput, String startInput,
                     String endInput, String durationInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        long scheduleId = InputValidation.id(scheduleIdInput, "schedule");
        ScheduleWindow window = validateWindow(dateInput, startInput, endInput, durationInput);
        return doctors.splitScheduleWindow(user.id(), scheduleId, window.date, window.start, window.end, window.slotMinutes);
    }

    public void update(UserAccount user, String scheduleId, String dateInput, String startInput,
                       String endInput, String status) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        long id = InputValidation.id(scheduleId, "schedule");
        LocalDate date = InputValidation.futureDate(dateInput, "date");
        LocalTime start = InputValidation.time(startInput, "startTime");
        LocalTime end = InputValidation.time(endInput, "endTime");
        if (!start.isBefore(end)) throw new ValidationException("endTime", "End time must be later than start time.");
        String validStatus = InputValidation.choice(status, "status", "AVAILABLE", "UNAVAILABLE");
        doctors.updateSchedule(user.id(), id, date, start, end, validStatus);
    }

    private static ScheduleWindow validateWindow(String dateInput, String startInput, String endInput,
                                                 String durationInput) throws ValidationException {
        LocalDate date = InputValidation.futureDate(dateInput, "date");
        LocalTime start = InputValidation.time(startInput, "startTime");
        LocalTime end = InputValidation.time(endInput, "endTime");
        if (!start.isBefore(end)) throw new ValidationException("endTime", "End time must be later than start time.");
        int slotMinutes = Integer.parseInt(InputValidation.choice(durationInput, "duration", "15", "30", "45", "60"));
        long windowMinutes = java.time.Duration.between(start, end).toMinutes();
        if (windowMinutes % slotMinutes != 0) {
            throw new ValidationException("duration", "The time window must divide evenly into the chosen appointment duration.");
        }
        return new ScheduleWindow(date, start, end, slotMinutes);
    }

    private record ScheduleWindow(LocalDate date, LocalTime start, LocalTime end, int slotMinutes) { }
}
