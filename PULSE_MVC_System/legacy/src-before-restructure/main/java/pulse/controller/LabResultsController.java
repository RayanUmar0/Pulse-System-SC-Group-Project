package pulse.controller;

import java.sql.SQLException;
import java.util.List;
import pulse.model.entity.Domain.LabResult;
import pulse.model.entity.Domain.ResultFile;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.LabRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

public final class LabResultsController {
    private final LabRepository labs;
    public LabResultsController() { this(new LabRepository()); }
    public LabResultsController(LabRepository labs) { this.labs=labs; }

    public List<LabResult> list(UserAccount user, String patientIdInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.DOCTOR);
        if (user.role() == Role.PATIENT) return labs.patientResults(user.id());
        long patientId = InputValidation.id(patientIdInput, "patient");
        List<LabResult> results = labs.doctorResults(user.id(), patientId);
        if (results.isEmpty() && !labs.doctorHasPatientAccess(user.id(), patientId))
            throw new ValidationException("patient", "You do not have permission to view this patient's reports.");
        return results;
    }

    public ResultFile open(UserAccount user, String patientIdInput, String resultIdInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.DOCTOR);
        long resultId = InputValidation.id(resultIdInput, "result");
        if (user.role() == Role.PATIENT) return labs.openPatientResult(user.id(), resultId);
        long patientId = InputValidation.id(patientIdInput, "patient");
        return labs.openDoctorResult(user.id(), patientId, resultId);
    }
}
