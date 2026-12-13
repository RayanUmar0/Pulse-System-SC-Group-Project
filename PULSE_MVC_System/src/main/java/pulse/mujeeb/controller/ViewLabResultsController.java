package pulse.mujeeb.controller;

import java.sql.SQLException;
import java.util.List;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.mujeeb.model.LabResult;

/**
 * Mujeeb - Use case: View Lab Test Results (Patient, or an authorized Doctor).
 * Call path: ViewLabResultsPanel -> loadResults(patientId) -> permission check -> LabResult.findByPatient
 *            "Open report" -> openReport(resultId) -> LabResult.findWithFile -> same permission check
 */
public class ViewLabResultsController {

    /** Doctor only: the patients who have an appointment with this doctor (alternate scenario 1). */
    public Result<List<LookupItem>> loadMyPatients() {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(LabResult.findPatientsOfDoctor(SessionContext.userId()), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** A patient sees their own results; a doctor only those of a patient they are allowed to access. */
    public Result<List<LabResult>> loadResults(long patientIdForDoctor) {
        try {
            long patientId;
            if (SessionContext.hasRole(Role.PATIENT)) {
                patientId = SessionContext.userId();
            } else if (SessionContext.hasRole(Role.DOCTOR)) {
                if (patientIdForDoctor <= 0) return Result.fail("Please select a patient.");
                if (!LabResult.doctorMayView(SessionContext.userId(), patientIdForDoctor)) {
                    return Result.fail("Access denied: this patient has no appointment with you.");
                }
                patientId = patientIdForDoctor;
            } else {
                return Result.fail(SessionContext.NOT_ALLOWED);
            }
            List<LabResult> found = LabResult.findByPatient(patientId);
            return Result.ok(found, found.isEmpty() ? "No lab test results available." : found.size() + " result(s).");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Loads one report file after checking it belongs to the patient / an allowed doctor. The report is not changed. */
    public Result<LabResult> openReport(long resultId) {
        if (resultId <= 0) return Result.fail("Select a result in the list first.");
        try {
            long[] owner = new long[1];
            LabResult result = LabResult.findWithFile(resultId, owner);
            if (result == null) return Result.fail("This result no longer exists.");
            boolean allowed = (SessionContext.hasRole(Role.PATIENT) && owner[0] == SessionContext.userId())
                    || (SessionContext.hasRole(Role.DOCTOR) && LabResult.doctorMayView(SessionContext.userId(), owner[0]));
            if (!allowed) return Result.fail("Access denied: you cannot open this report.");
            return Result.ok(result, "Opening " + result.getFileName() + " ...");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
