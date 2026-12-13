package pulse.controller;

import pulse.model.entity.Domain.Consultation;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.ClinicalRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.sql.SQLException;
import java.util.List;

/** Coordinates doctor diagnosis, disease linking and read-only patient consultation history. */
public final class ConsultationController {
    private final ClinicalRepository clinical;
    public ConsultationController() { this(new ClinicalRepository()); }
    public ConsultationController(ClinicalRepository clinical) { this.clinical=clinical; }

    public List<Consultation> readyAppointments(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        return clinical.appointmentsReadyForDoctor(user.id());
    }

    public void save(UserAccount user, String appointmentIdInput, String attendanceInput,
                     String symptomsInput, String diagnosisInput, String adviceInput,
                     String diseaseIdInput, String medicineInput, String instructionsInput)
            throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        long appointmentId = InputValidation.id(appointmentIdInput,"appointment");
        String attendance = InputValidation.choice(attendanceInput,"attendance","PRESENT","ABSENT");
        boolean present = "PRESENT".equals(attendance);
        String symptoms = present ? InputValidation.requiredText(symptomsInput,"symptoms",2,500) : "";
        String diagnosis = present ? InputValidation.optionalText(diagnosisInput,"diagnosis",1000) : "";
        String advice = present ? InputValidation.optionalText(adviceInput,"advice",1000) : "";
        if (present && diagnosis.isBlank() && advice.isBlank()) throw new ValidationException("diagnosis","Enter a diagnosis or advice before completing the consultation.");
        Long diseaseId = present && diseaseIdInput != null && !diseaseIdInput.isBlank()
                ? InputValidation.id(diseaseIdInput,"disease") : null;
        String medicine = present ? InputValidation.optionalText(medicineInput,"medicine",100) : "";
        String instructions = present ? InputValidation.optionalText(instructionsInput,"instructions",500) : "";
        if (!medicine.isBlank() && instructions.isBlank()) throw new ValidationException("instructions","Enter directions for the prescribed medicine.");
        if (medicine.isBlank()) instructions="";
        clinical.save(user.id(),appointmentId,attendance,symptoms,diagnosis,advice,diseaseId,medicine,instructions);
    }

    public List<Consultation> history(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.DOCTOR);
        return user.role()==Role.PATIENT ? clinical.patientHistory(user.id()) : clinical.doctorHistory(user.id());
    }
}
