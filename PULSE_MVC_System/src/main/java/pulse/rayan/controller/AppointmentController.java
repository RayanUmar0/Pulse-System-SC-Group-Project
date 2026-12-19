package pulse.rayan.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.rayan.model.Appointment;
import pulse.rayan.model.ScheduleSlot;

/**
 * Rayan - Use case: Make Appointment (Patient) and My Appointments (Patient / Doctor).
 * Call path: BookAppointmentPanel.onConfirmClicked() -> bookSlot(...) -> Validator -> Appointment.book(...)
 *            MyAppointmentsPanel.onCancelClicked()   -> cancelAppointment(id) -> Appointment.cancel(...)
 */
public class AppointmentController {

    public Result<List<LookupItem>> loadSpecialties() {
        try { return Result.ok(LookupItem.findActive(LookupList.SPECIALTY), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Step 4: doctors with a complete profile, optionally only one specialty. */
    public Result<List<LookupItem>> loadDoctors(long specialtyId) {
        try { return Result.ok(LookupItem.findBookableDoctors(specialtyId), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Step 6: the selected doctor's available dates and times. Empty = alternate 2 with suggestions. */
    public Result<List<ScheduleSlot>> loadFreeSlots(long doctorId, long specialtyId) {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (doctorId <= 0) return Result.fail("Please select a doctor.");
        try {
            List<ScheduleSlot> slots = Appointment.findFreeSlots(doctorId);
            if (slots.isEmpty()) {
                List<String> others = Appointment.findOtherDoctorsWithFreeSlots(doctorId, specialtyId);
                String suggestion = others.isEmpty() ? "No other doctor has free slots right now."
                        : "Doctors with free slots: " + String.join(", ", others) + ".";
                return Result.ok(slots, "No appointments available for this doctor. " + suggestion);
            }
            return Result.ok(slots, slots.size() + " free slot(s). Select one and confirm.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Steps 7-9: validates slot choice, type and the optional symptoms text, then books in one transaction.
     * If another patient took the slot first, returns "This time slot is no longer available." (alternate 1).
     */
    public Result<Long> bookSlot(long slotId, String type, String symptomsText) {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        if (slotId <= 0) errors.put("slot", "Select a free time slot from the list.");
        if (!"ONLINE".equals(type) && !"PHYSICAL".equals(type)) errors.put("type", "Choose Online or Physical.");
        String symptoms = Validator.optionalText(symptomsText, "symptoms", "Symptoms / reason", 200, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            long id = Appointment.book(SessionContext.userId(), slotId, type, symptoms);
            if (id == 0) return Result.fail("This time slot is no longer available. Please choose another slot.");
            return Result.ok(id, "Appointment #" + id + " confirmed. Choose Pay now to pay this appointment, or pay later from Make Payment.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Patient: own Appointment. Doctor: appointments booked with them. */
    public Result<List<Appointment>> loadMyAppointments() {
        try {
            if (SessionContext.hasRole(Role.PATIENT)) return Result.ok(Appointment.findByPatient(SessionContext.userId()), "");
            if (SessionContext.hasRole(Role.DOCTOR)) return Result.ok(Appointment.findByDoctor(SessionContext.userId()), "");
            return Result.fail(SessionContext.NOT_ALLOWED);
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Cancellation rule: only the patient or the doctor of the appointment, only while CONFIRMED and
     * before the start time. The slot becomes free again and a DEMO payment is marked REFUNDED.
     */
    public Result<Void> cancelAppointment(long appointmentId) {
        if (!SessionContext.hasRole(Role.PATIENT, Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (appointmentId <= 0) return Result.fail("Select an appointment first.");
        try {
            long[] owners = Appointment.findOwners(appointmentId);
            boolean mine = owners != null && (owners[0] == SessionContext.userId() || owners[1] == SessionContext.userId());
            if (!mine) return Result.fail("This appointment is not yours.");
            if (Appointment.cancel(appointmentId) == 0) {
                return Result.fail("Only a confirmed appointment that has not started yet can be cancelled.");
            }
            return Result.ok(null, "Appointment cancelled. The slot is free again; any demo payment was marked refunded.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
