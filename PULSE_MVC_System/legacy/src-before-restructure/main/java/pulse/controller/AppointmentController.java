package pulse.controller;

import pulse.model.entity.Domain.Appointment;
import pulse.model.entity.Domain.AppointmentType;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.ScheduleSlot;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.BookingRepository;
import pulse.model.repository.DoctorRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.sql.SQLException;
import java.util.List;

/** Controller for doctor-slot booking and appointment lists/cancellation. */
public final class AppointmentController {
    private final BookingRepository bookings;
    private final DoctorRepository doctors;
    public AppointmentController() { this(new BookingRepository(), new DoctorRepository()); }
    public AppointmentController(BookingRepository bookings, DoctorRepository doctors) { this.bookings=bookings; this.doctors=doctors; }

    public List<ScheduleSlot> availableSlots(UserAccount user, long doctorId) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        if (doctorId <= 0) throw new ValidationException("doctor", "Select a doctor first.");
        return doctors.availableSlots(doctorId);
    }

    public long book(UserAccount user, String scheduleId, String type, String reason) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        long slotId = InputValidation.id(scheduleId, "schedule");
        AppointmentType appointmentType;
        try { appointmentType = AppointmentType.valueOf(InputValidation.choice(type, "type", "ONLINE", "PHYSICAL")); }
        catch (IllegalArgumentException exception) { throw new ValidationException("type", "Choose Online or Physical."); }
        String cleanReason = InputValidation.optionalText(reason, "reason", 200);
        return bookings.bookDoctor(user.id(), slotId, appointmentType, cleanReason);
    }

    public List<Appointment> patientAppointments(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        return bookings.patientAppointments(user.id());
    }

    public List<Appointment> doctorAppointments(UserAccount user, boolean upcomingOnly) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        return bookings.doctorAppointments(user.id(), upcomingOnly);
    }

    public void cancel(UserAccount user, long appointmentId) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        if (appointmentId <= 0) throw new ValidationException("appointment", "Select an appointment first.");
        bookings.cancelAppointment(user.id(), appointmentId);
    }
}
