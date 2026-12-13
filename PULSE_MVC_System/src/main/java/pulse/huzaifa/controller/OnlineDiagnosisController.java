package pulse.huzaifa.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.huzaifa.model.Consultation;

/**
 * Huzaifa - Use case: Online Diagnosis (actor: Doctor, secondary: Patient).
 * Call path: OnlineDiagnosisPanel.onSaveClicked() -> saveConsultation(...) -> role + ownership + state checks
 *            -> Validator -> Consultation.save(...) (one transaction)
 */
public class OnlineDiagnosisController {

    /** Step 1: the doctor's ONLINE appointments (not cancelled). */
    public Result<List<Consultation>> loadMyOnlineAppointments() {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            return Result.ok(Consultation.findOnlineAppointmentsOfDoctor(SessionContext.userId()), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Step 2: details of one appointment (only the doctor of that appointment may open it). */
    public Result<Consultation> loadAppointment(long appointmentId) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (appointmentId <= 0) return Result.fail("Select an appointment from the list.");
        try {
            long[] owners = new long[2];
            Consultation found = Consultation.findByAppointment(appointmentId, owners);
            if (found == null || owners[0] != SessionContext.userId()) return Result.fail("This appointment is not yours.");
            return Result.ok(found, "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Linked disease dropdown, loaded from table disease (managed by the admin). */
    public Result<List<LookupItem>> loadDiseases() {
        try {
            return Result.ok(LookupItem.findDiseases(), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Steps 5-9 "Save and Complete".
     * PRESENT -> symptoms and diagnosis required; medicine optional, but instructions required when a medicine is given;
     *            consultation COMPLETED and appointment COMPLETED.
     * ABSENT  -> patient did not join (alternate 1): saved as INCOMPLETE, the appointment stays CONFIRMED
     *            so the doctor can record it later.
     */
    public Result<Void> saveConsultation(long appointmentId, boolean present, String symptomsText, String diagnosisText,
                                         String adviceText, long diseaseId, String medicineText, String instructionsText) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        Result<Consultation> loaded = loadAppointment(appointmentId);
        if (!loaded.isSuccess()) return Result.fail(loaded.getMessage());
        Consultation consultation = loaded.getData();
        if ("COMPLETED".equals(consultation.getStatus())) return Result.fail("This consultation is already completed.");
        if (!"CONFIRMED".equals(consultation.getAppointmentStatus())) return Result.fail("Only a booked (confirmed) appointment can be consulted.");
        if (consultation.getDate().isAfter(LocalDate.now())) {
            return Result.fail("The appointment day has not arrived yet (" + consultation.getDate() + ").");
        }
        Map<String, String> errors = new LinkedHashMap<>();
        consultation.setAttendance(present ? "PRESENT" : "ABSENT");
        if (present) {
            consultation.setSymptoms(Validator.requireText(symptomsText, "symptoms", "Symptoms", 3, 500, errors));
            consultation.setDiagnosis(Validator.requireText(diagnosisText, "diagnosis", "Diagnosis", 3, 1000, errors));
            consultation.setAdvice(Validator.optionalText(adviceText, "advice", "Advice", 1000, errors));
            String medicine = Validator.optionalText(medicineText, "medicine", "Medicine", 100, errors);
            String instructions = Validator.optionalText(instructionsText, "instructions", "Instructions", 500, errors);
            if (medicine != null && !medicine.isEmpty() && instructions != null && instructions.length() < 3) {
                errors.put("instructions", "Directions are required when a medicine is entered (e.g. 1 tablet twice a day).");
            }
            if (medicine != null && medicine.isEmpty() && instructions != null && !instructions.isEmpty()) {
                errors.put("medicine", "Enter the medicine name for these directions, or clear the directions.");
            }
            consultation.setMedicine(medicine == null ? "" : medicine);
            consultation.setInstructions(instructions == null ? "" : instructions);
            consultation.setDiseaseId(diseaseId);
        }
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            Consultation.save(consultation);
            return Result.ok(null, present ? "Consultation saved and completed. The prescription is now visible to the patient."
                    : "Saved as incomplete: the patient did not join. You can record it again later.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Consultation history: a patient sees their own, a doctor sees the ones they recorded. */
    public Result<List<Consultation>> loadHistory() {
        if (!SessionContext.hasRole(Role.PATIENT, Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            List<Consultation> history = SessionContext.hasRole(Role.PATIENT)
                    ? Consultation.findHistoryOfPatient(SessionContext.userId())
                    : Consultation.findHistoryOfDoctor(SessionContext.userId());
            return Result.ok(history, history.size() + " consultation(s).");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
