package pulse.blackbox.mujeeb;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import pulse.common.auth.controller.AuthController;
import pulse.common.db.DatabaseConnection;
import pulse.common.model.LookupItem;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.mujeeb.controller.LabCatalogueController;
import pulse.mujeeb.controller.ManageAccountsController;
import pulse.mujeeb.controller.SearchLabTestController;
import pulse.mujeeb.controller.UploadLabResultController;
import pulse.mujeeb.controller.ViewLabResultsController;
import pulse.mujeeb.model.LabResult;
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.LabTestRecord;
import pulse.mujeeb.model.Laboratory;

/**
 * Mujeeb - BLACK BOX TESTING OF THE SYSTEM: Mujeeb ke baqi sab use cases, ek ke baad ek, asal DB ke saath.
 *   1. Laboratories (Admin)          2. Lab Test Catalogue (Admin)    3. Manage User Accounts (Admin)
 *   4. Upload Lab Results (Lab Technician)                           5. View Lab Results (Patient / Doctor)
 * Har use case ka output agle use case ka input banta hai (lab -> test -> technician -> booking -> report -> view),
 * is liye yeh poore system ka black box test hai.
 */
public final class SystemBlackBoxTest {
    private static final String STAMP = String.valueOf(System.currentTimeMillis() % 100000);
    private static final char[] PASS = "secret123".toCharArray();

    private SystemBlackBoxTest() { }

    public static void main(String[] args) throws Exception {
        BlackBox box = new BlackBox("Black Box Test: Mujeeb's use cases, whole system (Mujeeb)");
        try {
            run(box);
        } finally {
            SessionContext.signOut();
            BlackBox.cleanUp();
        }
        box.writeMarkdown(Paths.get("blackbox-tests/mujeeb/RESULTS_SYSTEM.md"));
        if (box.getFailed() > 0) System.exit(1);
    }

    private static String email(String who) {
        return "bb-" + who + STAMP + "@pulse.test";
    }

    private static void run(BlackBox box) throws Exception {
        AuthController auth = new AuthController();
        User.insertAccount("Zz Bb Admin", email("admin"), PasswordHasher.hash(PASS), Role.ADMIN, 0);
        auth.signIn(email("admin"), PASS);

        // =====================================================================
        // 1. LABORATORIES - name 2..80, address 3..120, phone 03XXXXXXXXX, name unique in city
        // =====================================================================
        LabCatalogueController labs = new LabCatalogueController();
        String labName = "Zz Bb Lab " + STAMP;
        box.expectFieldError("LAB-01", "BVA (name min-1 = 1)", "name = \"Z\"", "Error under name",
                labs.saveLaboratory(0, "Z", "Street 1", "Zzbbcity", "0300-1234567"), "name");
        box.expectOk("LAB-02", "BVA (name min = 2)", "name = \"Zz\"", "Laboratory added",
                labs.saveLaboratory(0, "Zz", "Street 1", "Zzbbcity", "0300-1234567"));
        box.expectFieldError("LAB-03", "BVA (name max+1 = 81)", "name = 81 characters", "Error under name",
                labs.saveLaboratory(0, "Zz " + "a".repeat(78), "Street 1", "Zzbbcity", "0300-1234567"), "name");
        box.expectOk("LAB-04", "EP valid (phone with dash)", "phone = 0300-1112222", "Laboratory added",
                labs.saveLaboratory(0, labName, "Street 1", "Zzbbcity", "0300-1112222"));
        box.expectFieldError("LAB-05", "EP invalid (phone 04..)", "phone = 04001234567", "Error under contact",
                labs.saveLaboratory(0, "Zz Bb Lab Two", "Street 1", "Zzbbcity", "04001234567"), "contact");
        box.expectFieldError("LAB-06", "BVA (phone 10 digits)", "phone = 0300123456", "Error under contact",
                labs.saveLaboratory(0, "Zz Bb Lab Two", "Street 1", "Zzbbcity", "0300123456"), "contact");
        box.expectFieldError("LAB-07", "BVA (phone 12 digits)", "phone = 030012345678", "Error under contact",
                labs.saveLaboratory(0, "Zz Bb Lab Two", "Street 1", "Zzbbcity", "030012345678"), "contact");
        box.expectFieldError("LAB-08", "EP invalid (duplicate)", "same lab name in same city", "Error 'already exists in Zzbbcity'",
                labs.saveLaboratory(0, labName, "Street 9", "Zzbbcity", "0300-1112222"), "name");
        box.expectFieldError("LAB-09", "BVA (address 2 chars)", "address = \"St\"", "Error under address",
                labs.saveLaboratory(0, "Zz Bb Lab Two", "St", "Zzbbcity", "0300-1112222"), "address");
        long labId = 0;
        for (Laboratory l : labs.loadLaboratories().getData()) if (l.getName().equals(labName)) labId = l.getId();

        // =====================================================================
        // 2. LAB TEST CATALOGUE - name 2..80, price 0.01 .. 1,000,000 (2 decimals), lab required
        // =====================================================================
        String testName = "Zz Bb Lipid " + STAMP;
        box.expectFieldError("CAT-01", "EP invalid (no lab)", "lab = \"Select...\" (0)", "Error under lab",
                labs.saveTest(0, 0, "Zz Bb Test", "Zz Bb Category", "100", "", true), "lab");
        box.expectFieldError("CAT-02", "BVA (price 0)", "price = 0", "Error 'greater than 0'",
                labs.saveTest(0, labId, "Zz Bb Test A", "Zz Bb Category", "0", "", true), "price");
        box.expectOk("CAT-03", "BVA (price 0.01)", "price = 0.01", "Lab test added",
                labs.saveTest(0, labId, "Zz Bb Test B", "Zz Bb Category", "0.01", "", true));
        box.expectOk("CAT-04", "BVA (price 1,000,000)", "price = 1000000", "Lab test added",
                labs.saveTest(0, labId, "Zz Bb Test C", "Zz Bb Category", "1000000", "", true));
        box.expectFieldError("CAT-05", "BVA (price 1,000,000.01)", "price = 1000000.01", "Error 'cannot be more than'",
                labs.saveTest(0, labId, "Zz Bb Test D", "Zz Bb Category", "1000000.01", "", true), "price");
        box.expectFieldError("CAT-06", "EP invalid (3 decimals)", "price = 10.555", "Error 'at most 2 decimal places'",
                labs.saveTest(0, labId, "Zz Bb Test E", "Zz Bb Category", "10.555", "", true), "price");
        box.expectFieldError("CAT-07", "EP invalid (text)", "price = abc", "Error 'must be a number'",
                labs.saveTest(0, labId, "Zz Bb Test F", "Zz Bb Category", "abc", "", true), "price");
        box.expectFieldError("CAT-08", "BVA (name 81)", "test name = 81 characters", "Error under name",
                labs.saveTest(0, labId, "Zz " + "a".repeat(78), "Zz Bb Category", "100", "", true), "name");
        box.expectOk("CAT-09", "EP valid (new category)", "category typed = \"zz bb new category\"", "Lab test added, category saved",
                labs.saveTest(0, labId, testName, "zz bb new category", "1500", "Fast 12 hours", true));
        boolean listed = false;
        for (LookupItem c : new SearchLabTestController().loadCategories().getData()) listed |= c.getName().equals("Zz Bb New Category");
        box.expectTrue("CAT-10", "Output check", "Search Lab Test category dropdown", "\"Zz Bb New Category\" is listed",
                listed ? "listed" : "not listed", listed);
        box.expectRefused("CAT-11", "EP invalid (duplicate)", "same test name, same lab", "Refused 'already offers a test'",
                labs.saveTest(0, labId, testName, "Zz Bb Category", "1500", "", true), "already offers");
        long testId = 0;
        for (LabTest t : labs.loadTests().getData()) if (t.getTestName().equals(testName)) testId = t.getId();

        // =====================================================================
        // 3. MANAGE USER ACCOUNTS - name 2..100, valid unique email, password 8..64 with letter+digit
        // =====================================================================
        ManageAccountsController accounts = new ManageAccountsController();
        box.expectFieldError("ACC-01", "BVA (name 1 char)", "name = \"A\"", "Error under name",
                accounts.createAccount("A", email("a1"), PASS, PASS, Role.PATIENT, 0), "name");
        box.expectOk("ACC-02", "BVA (name 2 chars)", "name = \"Al\"", "Account created",
                accounts.createAccount("Al", email("a2"), PASS, PASS, Role.PATIENT, 0));
        box.expectOk("ACC-03", "BVA (name 100 chars)", "name = 100 letters", "Account created",
                accounts.createAccount("Zz " + "a".repeat(97), email("a3"), PASS, PASS, Role.PATIENT, 0));
        box.expectFieldError("ACC-04", "BVA (name 101 chars)", "name = 101 letters", "Error under name",
                accounts.createAccount("Zz " + "a".repeat(98), email("a4"), PASS, PASS, Role.PATIENT, 0), "name");
        box.expectFieldError("ACC-05", "EP invalid (digits in name)", "name = \"Ali2\"", "Error under name",
                accounts.createAccount("Ali2", email("a5"), PASS, PASS, Role.PATIENT, 0), "name");
        box.expectFieldError("ACC-06", "EP invalid (email)", "email = \"ali.example.com\"", "Error under email",
                accounts.createAccount("Zz Ali", "ali.example.com", PASS, PASS, Role.PATIENT, 0), "email");
        box.expectFieldError("ACC-07", "EP invalid (duplicate email)", "email already registered", "Error 'already registered'",
                accounts.createAccount("Zz Ali", email("a2"), PASS, PASS, Role.PATIENT, 0), "email");
        char[] seven = "abcde12".toCharArray();
        char[] eight = "abcdef12".toCharArray();
        char[] sixtyFour = ("a1" + "b".repeat(62)).toCharArray();
        char[] sixtyFive = ("a1" + "b".repeat(63)).toCharArray();
        box.expectFieldError("ACC-08", "BVA (password 7)", "password = 7 chars", "Error 'must be 8 to 64'",
                accounts.createAccount("Zz Ali", email("a8"), seven, seven, Role.PATIENT, 0), "password");
        box.expectOk("ACC-09", "BVA (password 8)", "password = 8 chars", "Account created",
                accounts.createAccount("Zz Ali", email("a9"), eight, eight, Role.PATIENT, 0));
        box.expectOk("ACC-10", "BVA (password 64)", "password = 64 chars", "Account created",
                accounts.createAccount("Zz Ali", email("a10"), sixtyFour, sixtyFour, Role.PATIENT, 0));
        box.expectFieldError("ACC-11", "BVA (password 65)", "password = 65 chars", "Error 'must be 8 to 64'",
                accounts.createAccount("Zz Ali", email("a11"), sixtyFive, sixtyFive, Role.PATIENT, 0), "password");
        box.expectFieldError("ACC-12", "EP invalid (no digit)", "password = \"abcdefgh\"", "Error 'letter and one number'",
                accounts.createAccount("Zz Ali", email("a12"), "abcdefgh".toCharArray(), "abcdefgh".toCharArray(), Role.PATIENT, 0), "password");
        box.expectFieldError("ACC-13", "EP invalid (confirm differs)", "confirm = other password", "Error under confirm",
                accounts.createAccount("Zz Ali", email("a13"), PASS, "secret124".toCharArray(), Role.PATIENT, 0), "confirm");
        box.expectFieldError("ACC-14", "EP invalid (no role)", "role = not chosen", "Error under role",
                accounts.createAccount("Zz Ali", email("a14"), PASS, PASS, null, 0), "role");
        box.expectFieldError("ACC-15", "DT (technician, no lab)", "role = Lab Technician, lab = none", "Error under lab",
                accounts.createAccount("Zz Tech", email("tech"), PASS, PASS, Role.LAB_TECHNICIAN, 0), "lab");
        Result<Long> tech = accounts.createAccount("Zz Tech", email("tech"), PASS, PASS, Role.LAB_TECHNICIAN, labId);
        box.expectOk("ACC-16", "DT (technician + lab)", "role = Lab Technician, lab = Zz Bb Lab", "Account created", tech);
        long techId = tech.isSuccess() ? tech.getData() : 0;
        box.expectOk("ACC-17", "EP valid (update)", "change name to \"Zz Tech Updated\"", "Account updated",
                accounts.updateAccount(techId, "Zz Tech Updated", email("tech"), Role.LAB_TECHNICIAN, labId));
        box.expectOk("ACC-18", "State (active -> inactive)", "Deactivate technician", "Account deactivated",
                accounts.setActive(techId, false));
        box.expectRefused("ACC-19", "State (inactive -> inactive)", "Deactivate again", "Refused 'already inactive'",
                accounts.setActive(techId, false), "already inactive");
        Result<?> blocked = auth.signIn(email("tech"), PASS);
        box.expectTrue("ACC-20", "Output check", "Deactivated technician signs in", "Sign in refused",
                BlackBox.actual(blocked), !blocked.isSuccess());
        auth.signIn(email("admin"), PASS);
        box.expectOk("ACC-21", "State (inactive -> active)", "Reactivate technician", "Account reactivated",
                accounts.setActive(techId, true));
        box.expectOk("ACC-22", "BVA (search 100 chars)", "search text = 100 chars", "Accepted",
                accounts.search("a".repeat(100), null));
        box.expectFieldError("ACC-23", "BVA (search 101 chars)", "search text = 101 chars", "Error under search",
                accounts.search("a".repeat(101), null), "search");
        box.expectRefused("ACC-24", "EP invalid (no selection)", "Save with no account selected (id 0)", "Refused 'Select an account'",
                accounts.updateAccount(0, "Zz Ali", email("x"), Role.PATIENT, 0), "Select an account");

        // =====================================================================
        // 4. UPLOAD LAB RESULTS (Lab Technician)
        //    Patient ID: whole number >= 1, file: PDF/PNG/JPG (real signature), 1 byte .. 5 MB, report date <= today
        // =====================================================================
        auth.register("Zz Bb Patient", email("patient"), PASS, PASS, Role.PATIENT);
        auth.signIn(email("patient"), PASS);
        long patientId = SessionContext.userId();
        new SearchLabTestController().bookTest(testId, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

        auth.signIn(email("tech"), PASS);
        UploadLabResultController upload = new UploadLabResultController();
        String pid = String.valueOf(patientId);
        box.expectFieldError("UPL-01", "EP invalid (empty)", "patient ID = \"\"", "Error under Patient ID",
                upload.findRecords(""), "patientId");
        box.expectFieldError("UPL-02", "EP invalid (text)", "patient ID = \"abc\"", "Error 'whole number'",
                upload.findRecords("abc"), "patientId");
        box.expectFieldError("UPL-03", "BVA (min-1 = 0)", "patient ID = 0", "Error 'between 1 and ...'",
                upload.findRecords("0"), "patientId");
        box.expectRefused("UPL-04", "EP valid but unknown", "patient ID = 999999999", "Refused 'not found for your laboratory'",
                upload.findRecords("999999999"), "not found");
        Result<List<LabTestRecord>> found = upload.findRecords(pid);
        box.expectTrue("UPL-05", "EP valid", "patient ID = new patient", "1 booked record found", BlackBox.actual(found),
                found.isSuccess() && found.getData().size() == 1);
        long recordId = found.isSuccess() ? found.getData().get(0).getId() : 0;

        Path dir = Files.createTempDirectory("zz-bb-upload");
        Path pdf = dir.resolve("report.pdf");
        Files.write(pdf, "%PDF-1.4\n% black box test report\n".getBytes());
        Path empty = Files.write(dir.resolve("empty.pdf"), new byte[0]);
        Path fakePdf = Files.write(dir.resolve("fake.pdf"), new byte[] { 0x4D, 0x5A, 1, 2, 3 });   // .exe bytes, .pdf naam
        Path exe = Files.write(dir.resolve("report.exe"), "%PDF-1.4\n".getBytes());              // PDF bytes, .exe naam
        Path png = Files.write(dir.resolve("scan.png"), new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A });
        Path exactly5Mb = Files.write(dir.resolve("big.pdf"), pdfOfSize(UploadLabResultController.MAX_FILE_BYTES));
        Path over5Mb = Files.write(dir.resolve("bigger.pdf"), pdfOfSize(UploadLabResultController.MAX_FILE_BYTES + 1));

        LocalDate today = LocalDate.now();
        box.expectFieldError("UPL-06", "BVA (report date tomorrow)", "report date = today + 1", "Error 'cannot be in the future'",
                upload.uploadResult(pid, recordId, today.plusDays(1), pdf), "reportDate");
        box.expectFieldError("UPL-07", "DT (report before test date)", "report today, test tomorrow", "Error 'cannot be before the test date'",
                upload.uploadResult(pid, recordId, today, pdf), "reportDate");
        moveRecordToToday(recordId); // setup: test ab aaj ho chuka hai
        box.expectFieldError("UPL-08", "EP invalid (no file)", "file = not chosen", "Error under file",
                upload.uploadResult(pid, recordId, today, null), "file");
        box.expectFieldError("UPL-09", "BVA (0 bytes)", "file = empty.pdf (0 bytes)", "Error 'file is empty'",
                upload.uploadResult(pid, recordId, today, empty), "file");
        box.expectFieldError("UPL-10", "EP invalid (fake PDF)", "fake.pdf (really an .exe)", "Error 'Only real PDF, PNG or JPG'",
                upload.uploadResult(pid, recordId, today, fakePdf), "file");
        box.expectFieldError("UPL-11", "EP invalid (.exe name)", "report.exe", "Error 'Only real PDF, PNG or JPG'",
                upload.uploadResult(pid, recordId, today, exe), "file");
        box.expectFieldError("UPL-12", "EP invalid (no record)", "record = not selected", "Error under record",
                upload.uploadResult(pid, 0, today, pdf), "record");
        box.expectFieldError("UPL-13", "BVA (5 MB + 1 byte)", "bigger.pdf = 5,242,881 bytes", "Error 'larger than 5 MB'",
                upload.uploadResult(pid, recordId, today, over5Mb), "file");
        box.expectTrue("UPL-14", "EP valid (PNG)", "scan.png with PNG signature", "Accepted as image/png",
                String.valueOf(UploadLabResultController.detectType("scan.png", Files.readAllBytes(png))),
                "image/png".equals(UploadLabResultController.detectType("scan.png", Files.readAllBytes(png))));
        box.expectOk("UPL-15", "BVA (exactly 5 MB)", "big.pdf = 5,242,880 bytes, report date today", "Uploaded successfully",
                upload.uploadResult(pid, recordId, today, exactly5Mb));
        box.expectRefused("UPL-16", "State (already completed)", "upload again for same record", "Refused (record no longer waiting)",
                upload.uploadResult(pid, recordId, today, pdf), "");
        for (Path p : Arrays.asList(pdf, empty, fakePdf, exe, png, exactly5Mb, over5Mb)) Files.deleteIfExists(p);
        Files.deleteIfExists(dir);

        // =====================================================================
        // 5. VIEW LAB RESULTS - patient sees own, other patient / other doctor are denied
        // =====================================================================
        ViewLabResultsController view = new ViewLabResultsController();
        auth.signIn(email("patient"), PASS);
        Result<List<LabResult>> mine = view.loadResults(0);
        box.expectTrue("VLR-01", "EP valid (owner)", "patient opens My Lab Results", "1 result listed", BlackBox.actual(mine),
                mine.isSuccess() && mine.getData().size() == 1);
        long resultId = mine.isSuccess() && !mine.getData().isEmpty() ? mine.getData().get(0).getId() : 0;
        Result<LabResult> opened = view.openReport(resultId);
        box.expectTrue("VLR-02", "Output check", "patient opens the report", "5,242,880 bytes, same file as uploaded",
                BlackBox.actual(opened), opened.isSuccess() && opened.getData().getContent().length == UploadLabResultController.MAX_FILE_BYTES);
        box.expectRefused("VLR-03", "EP invalid (no selection)", "open with no result selected (id 0)", "Refused 'Select a result'",
                view.openReport(0), "Select a result");

        auth.register("Zz Bb Other Patient", email("patient2"), PASS, PASS, Role.PATIENT);
        auth.signIn(email("patient2"), PASS);
        Result<List<LabResult>> others = view.loadResults(0);
        box.expectTrue("VLR-04", "EP (patient with no results)", "other patient opens My Lab Results", "0 rows, 'No lab test results available.'",
                BlackBox.actual(others), others.isSuccess() && others.getData().isEmpty());
        box.expectRefused("VLR-05", "EP invalid (not owner)", "other patient opens first patient's report", "Refused 'Access denied'",
                view.openReport(resultId), "Access denied");

        auth.register("Zz Bb Doctor", email("doctor"), PASS, PASS, Role.DOCTOR);
        auth.signIn(email("doctor"), PASS);
        box.expectRefused("VLR-06", "DT (doctor, no appointment)", "doctor opens patient's results", "Refused 'no appointment with you'",
                view.loadResults(patientId), "no appointment");
        box.expectRefused("VLR-07", "DT (doctor, no patient chosen)", "doctor, patient = none", "Refused 'Please select a patient'",
                view.loadResults(0), "select a patient");
        auth.signIn(email("tech"), PASS);
        box.expectRefused("VLR-08", "DT (role = technician)", "technician opens View Lab Results", "Refused (not allowed)",
                view.loadResults(patientId), "");
    }

    /** "%PDF" se shuru hone wali file, bilkul itne bytes ki. */
    private static byte[] pdfOfSize(long size) {
        byte[] bytes = new byte[(int) size];
        Arrays.fill(bytes, (byte) ' ');
        byte[] header = "%PDF-1.4\n".getBytes();
        System.arraycopy(header, 0, bytes, 0, header.length);
        return bytes;
    }

    /** Setup only: booking ki date aaj kar dete hain taake report aaj ki date par upload ho sake. */
    private static void moveRecordToToday(long recordId) throws Exception {
        try (Connection c = DatabaseConnection.open();
             PreparedStatement move = c.prepareStatement("UPDATE lab_test_record SET appointment_date = CURDATE() WHERE record_id = ?")) {
            move.setLong(1, recordId);
            move.executeUpdate();
        }
    }
}
