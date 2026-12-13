package pulse.mujeeb.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.mujeeb.model.LabTestRecord;
import pulse.mujeeb.model.LabResult;

/**
 * Mujeeb - Use case: Upload Lab Test Results (Lab Technician).
 * Call path: UploadLabResultPanel.onFindClicked()   -> findRecords(patientIdText) -> LabTestRecord.findUploadable
 *            UploadLabResultPanel.onUploadClicked() -> uploadResult(...) -> file checks -> LabResult.insert
 */
public class UploadLabResultController {
    /** Largest report file accepted: 5 MB. */
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    /** Records of the lab still waiting for a report, so the technician can see which patient IDs need uploads. */
    public Result<List<LabTestRecord>> loadWaitingForMyLab() {
        if (!SessionContext.hasRole(Role.LAB_TECHNICIAN)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            long labId = LabTestRecord.findLabOfTechnician(SessionContext.userId());
            if (labId == 0) return Result.fail("Your account is not assigned to a laboratory. Ask the administrator.");
            return Result.ok(LabTestRecord.findWaitingForLab(labId), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Steps 2-4: patient ID -> that patient's booked records at the technician's laboratory. */
    public Result<List<LabTestRecord>> findRecords(String patientIdText) {
        if (!SessionContext.hasRole(Role.LAB_TECHNICIAN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        Integer patientId = Validator.requireWholeNumber(patientIdText, "patientId", "Patient ID", 1, Integer.MAX_VALUE, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            long labId = LabTestRecord.findLabOfTechnician(SessionContext.userId());
            if (labId == 0) return Result.fail("Your account is not assigned to a laboratory. Ask the administrator.");
            List<LabTestRecord> found = LabTestRecord.findUploadable(patientId, labId);
            if (found.isEmpty()) return Result.fail("Patient or test record not found for your laboratory.");
            return Result.ok(found, "Select the test record, then choose the report file.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Steps 5-8: validates the record (must be one returned for this patient + lab), the report date
     * (not in the future, not before the test date) and the file (extension, real file signature, size).
     */
    public Result<Void> uploadResult(String patientIdText, long recordId, LocalDate reportDate, Path file) {
        if (!SessionContext.hasRole(Role.LAB_TECHNICIAN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        Result<List<LabTestRecord>> allowed = findRecords(patientIdText);
        if (!allowed.isSuccess()) return allowed.getFieldErrors().isEmpty() ? Result.fail(allowed.getMessage()) : Result.invalid(allowed.getFieldErrors());
        LabTestRecord record = null;
        for (LabTestRecord candidate : allowed.getData()) if (candidate.getId() == recordId) record = candidate;
        if (record == null) errors.put("record", "Please select a test record from the list.");
        LocalDate date = Validator.requireTodayOrPast(reportDate, "reportDate", "Report date", errors);
        if (date != null && record != null && date.isBefore(record.getTestDate())) {
            errors.put("reportDate", "Report date cannot be before the test date (" + record.getTestDate() + ").");
        }
        String mimeType = null;
        byte[] content = null;
        if (file == null) {
            errors.put("file", "Choose the report file (PDF, PNG or JPG).");
        } else {
            try {
                long size = Files.size(file);
                if (size == 0) errors.put("file", "The file is empty.");
                else if (size > MAX_FILE_BYTES) errors.put("file", "The file is larger than 5 MB.");
                else {
                    content = Files.readAllBytes(file);
                    mimeType = detectType(file.getFileName().toString(), content);
                    if (mimeType == null) errors.put("file", "Only real PDF, PNG or JPG files are accepted.");
                }
            } catch (IOException exception) {
                errors.put("file", "The file could not be read.");
            }
        }
        if (!errors.isEmpty()) return Result.invalid(errors);
        String fileName = file.getFileName().toString();
        if (fileName.length() > 120) fileName = fileName.substring(fileName.length() - 120);
        try {
            LabResult.insert(recordId, date, fileName, mimeType, content, SessionContext.userId());
            return Result.ok(null, "Lab test result uploaded successfully.");
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) return Result.fail("A report is already uploaded for this test record.");
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Returns the MIME type when BOTH the extension and the first bytes (magic number) match, else null.
     * PDF starts with "%PDF", PNG with 89 50 4E 47, JPG with FF D8 FF.
     */
    public static String detectType(String fileName, byte[] bytes) {
        String name = fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf") && startsWith(bytes, 0x25, 0x50, 0x44, 0x46)) return "application/pdf";
        if (name.endsWith(".png") && startsWith(bytes, 0x89, 0x50, 0x4E, 0x47)) return "image/png";
        if ((name.endsWith(".jpg") || name.endsWith(".jpeg")) && startsWith(bytes, 0xFF, 0xD8, 0xFF)) return "image/jpeg";
        return null;
    }

    private static boolean startsWith(byte[] bytes, int... signature) {
        if (bytes == null || bytes.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) if ((bytes[i] & 0xFF) != signature[i]) return false;
        return true;
    }
}
