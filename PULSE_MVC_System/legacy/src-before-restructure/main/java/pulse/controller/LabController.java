package pulse.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import pulse.model.entity.Domain.LabOffering;
import pulse.model.entity.Domain.LabRecord;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.LabRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

/** Validates lab-search, lab booking and upload form data before calling SQL repositories. */
public final class LabController {
    private static final long MAX_REPORT_BYTES = 10L * 1024 * 1024;
    private final LabRepository labs;
    public LabController() { this(new LabRepository()); }
    public LabController(LabRepository labs) { this.labs=labs; }

    public List<LabOffering> search(UserAccount user, String name, String category,
                                   String lab, String city) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        return labs.searchTests(user.id(), InputValidation.searchText(name,"testName",80),
                InputValidation.searchText(category,"category",40), InputValidation.searchText(lab,"laboratory",80),
                InputValidation.searchText(city,"location",50));
    }

    public List<String> values(String filter) throws SQLException { return labs.distinctValues(filter); }

    public long book(UserAccount user, String testId, String dateInput,
                     String timeInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        long id = InputValidation.id(testId, "test");
        LocalDate date = InputValidation.futureDate(dateInput, "date");
        LocalTime time = InputValidation.time(timeInput, "time");
        return labs.bookTest(user.id(), id, date, time);
    }

    public List<LabRecord> uploadQueue(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.LAB_TECHNICIAN);
        return labs.uploadQueue(user.id());
    }

    public void upload(UserAccount user, String recordId, String reportDateInput,
                       Path file) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.LAB_TECHNICIAN);
        long id = InputValidation.id(recordId, "record");
        LocalDate reportDate = InputValidation.pastOrTodayDate(reportDateInput, "reportDate");
        if (file == null || !Files.isRegularFile(file)) throw new ValidationException("file", "Choose a report file.");
        try {
            long size = Files.size(file);
            if (size < 8 || size > MAX_REPORT_BYTES) throw new ValidationException("file", "Select a report from 8 bytes to 10 MB.");
            String fileName = file.getFileName().toString();
            if (fileName.length() > 120 || !fileName.matches("[A-Za-z0-9][A-Za-z0-9._ -]{0,119}"))
                throw new ValidationException("file", "Use a simple report filename with letters, numbers, spaces, dots, hyphens or underscores.");
            byte[] content = Files.readAllBytes(file);
            String mime = sniffMime(content);
            if (mime == null) throw new ValidationException("file", "Report must contain a valid PDF, JPG or PNG file.");
            labs.uploadResult(user.id(), id, reportDate, fileName, mime, content);
        } catch (IOException exception) {
            throw new ValidationException("file", "The selected report could not be read.");
        }
    }


     

    private String sniffMime(byte[] data) {
        if (data.length >= 5 && data[0]=='%' && data[1]=='P' && data[2]=='D' && data[3]=='F' && data[4]=='-') return "application/pdf";
        if (data.length >= 8 && (data[0] & 0xff)==0x89 && data[1]=='P' && data[2]=='N' && data[3]=='G'
                && (data[4] & 0xff)==0x0d && (data[5] & 0xff)==0x0a && (data[6] & 0xff)==0x1a && (data[7] & 0xff)==0x0a) return "image/png";
        if (data.length >= 3 && (data[0] & 0xff)==0xff && (data[1] & 0xff)==0xd8 && (data[2] & 0xff)==0xff) return "image/jpeg";
        return null;
    }
}
