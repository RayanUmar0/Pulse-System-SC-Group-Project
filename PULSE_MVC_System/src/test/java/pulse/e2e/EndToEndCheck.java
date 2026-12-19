package pulse.e2e;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import pulse.common.auth.controller.AuthController;
import pulse.common.db.DatabaseConnection;
import pulse.common.model.LookupItem;
import pulse.common.home.controller.HomeController;
import pulse.common.lookup.controller.LookupAdminController;
import pulse.common.model.LookupList;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.huzaifa.controller.DoctorProfileController;
import pulse.huzaifa.controller.OnlineDiagnosisController;
import pulse.huzaifa.controller.PatientProfileController;
import pulse.huzaifa.controller.SearchDoctorController;
import pulse.huzaifa.model.Consultation;
import pulse.huzaifa.model.DoctorProfile;
import pulse.mujeeb.controller.LabCatalogueController;
import pulse.mujeeb.controller.ManageAccountsController;
import pulse.mujeeb.controller.SearchLabTestController;
import pulse.mujeeb.controller.UploadLabResultController;
import pulse.mujeeb.controller.ViewLabResultsController;
import pulse.mujeeb.model.LabResult;
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.LabTestRecord;
import pulse.mujeeb.model.Laboratory;
import pulse.rayan.controller.AppointmentController;
import pulse.rayan.controller.DiseaseController;
import pulse.rayan.controller.PaymentController;
import pulse.rayan.controller.ScheduleController;
import pulse.rayan.model.Appointment;
import pulse.rayan.model.BillItem;
import pulse.rayan.model.ScheduleSlot;

/**
 * ./e2e-check.sh : walks through every use case through the real Controllers and the real database,
 * exactly like the screens do (View -> Controller -> Repository -> MySQL).
 * All test rows use the prefix "Zz" / e2e-*@pulse.test and are DELETED again at the end,
 * so the existing data is never changed.
 */
public final class EndToEndCheck {
    private static int passed = 0;
    private static int failed = 0;
    private static final String STAMP = String.valueOf(System.currentTimeMillis() % 100000);
    private static final char[] PASS = "secret123".toCharArray();

    private EndToEndCheck() { }

    public static void main(String[] args) throws Exception {
        try {
            run();
        } finally {
            SessionContext.signOut();
            cleanUp();
        }
        System.out.println(passed + " end-to-end checks passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }

    private static void run() throws Exception {
        AuthController auth = new AuthController();
        String patientEmail = "e2e-patient" + STAMP + "@pulse.test";
        String secondPatientEmail = "e2e-patient2" + STAMP + "@pulse.test";
        String doctorEmail = "e2e-doctor" + STAMP + "@pulse.test";
        String otherDoctorEmail = "e2e-doctor2" + STAMP + "@pulse.test";
        String techEmail = "e2e-tech" + STAMP + "@pulse.test";
        String adminEmail = "e2e-admin" + STAMP + "@pulse.test";

        // ---------- Register / Sign in (common) ----------
        check("register: invalid fields rejected", auth.register("A1", "bad", "short".toCharArray(), "x".toCharArray(), Role.PATIENT)
                .getFieldErrors().size() >= 3);
        check("register patient", auth.register("Zz Patient", patientEmail, PASS, PASS, Role.PATIENT).isSuccess());
        Result<Long> secondPatient = auth.register("Zz Patient Two", secondPatientEmail, PASS, PASS, Role.PATIENT);
        check("register second patient for concurrent booking", secondPatient.isSuccess());
        long secondPatientId = secondPatient.getData();
        check("register duplicate email rejected", auth.register("Zz Patient", patientEmail, PASS, PASS, Role.PATIENT)
                .getFieldErrors().containsKey("email"));
        check("register doctor", auth.register("Zz Doctor", doctorEmail, PASS, PASS, Role.DOCTOR).isSuccess());
        check("register second doctor", auth.register("Zz Other Doctor", otherDoctorEmail, PASS, PASS, Role.DOCTOR).isSuccess());
        check("wrong password rejected", !auth.signIn(patientEmail, "wrong1234".toCharArray()).isSuccess());
        User.insertAccount("Zz Admin", adminEmail, PasswordHasher.hash(PASS), Role.ADMIN, 0);
        check("first admin refused while an admin exists", !auth.createFirstAdmin("Zz X", "e2e-x@pulse.test", PASS, PASS).isSuccess());

        // ---------- Admin: lookups, labs, catalogue, accounts, diseases ----------
        check("admin signs in, role from DB", auth.signIn(adminEmail, PASS).getData().getRole() == Role.ADMIN);
        LookupAdminController lookupsAdmin = new LookupAdminController();
        check("lookup: add category", lookupsAdmin.addValue(LookupList.TEST_CATEGORY, "zz test hormones").isSuccess());
        check("lookup: duplicate refused", !lookupsAdmin.addValue(LookupList.TEST_CATEGORY, "ZZ TEST HORMONES").isSuccess());
        LabCatalogueController catalogue = new LabCatalogueController();
        check("lab: invalid phone rejected", catalogue.saveLaboratory(0, "Zz Lab", "Street 1", "Zzcity", "123").getFieldErrors().containsKey("contact"));
        check("lab: saved with NEW city", catalogue.saveLaboratory(0, "Zz Lab " + STAMP, "Street 1", "zzcity", "0300-1112222").isSuccess());
        long labId = 0;
        for (Laboratory l : catalogue.loadLaboratories().getData()) if (l.getName().equals("Zz Lab " + STAMP)) labId = l.getId();
        check("lab: found again", labId > 0);
        check("catalogue: placeholder lab rejected", catalogue.saveTest(0, 0, "Zz Test", "Blood", "100", "", true).getFieldErrors().containsKey("lab"));
        check("catalogue: test with NEW category", catalogue.saveTest(0, labId, "Zz Vitamin " + STAMP, "zz test vitamins", "1200", "Fast 8 hours", true).isSuccess());
        boolean categoryListed = false;
        for (LookupItem c : new SearchLabTestController().loadCategories().getData()) categoryListed |= c.getName().equals("Zz Test Vitamins");
        check("dynamic dropdown: new category appears in patient filter", categoryListed);
        ManageAccountsController accounts = new ManageAccountsController();
        check("accounts: technician without lab rejected", accounts.createAccount("Zz Tech", techEmail, PASS, PASS, Role.LAB_TECHNICIAN, 0)
                .getFieldErrors().containsKey("lab"));
        Result<Long> tech = accounts.createAccount("Zz Tech", techEmail, PASS, PASS, Role.LAB_TECHNICIAN, labId);
        check("accounts: technician created with lab", tech.isSuccess());
        check("accounts: update name", accounts.updateAccount(tech.getData(), "Zz Tech Updated", techEmail, Role.LAB_TECHNICIAN, labId).isSuccess());
        check("accounts: deactivate", accounts.setActive(tech.getData(), false).isSuccess());
        check("deactivated account cannot sign in", !new AuthController().signIn(techEmail, PASS).isSuccess());
        auth.signIn(adminEmail, PASS);
        check("accounts: reactivate", accounts.setActive(tech.getData(), true).isSuccess());
        check("accounts: change log written", !accounts.loadRecentChanges().getData().isEmpty());
        DiseaseController diseases = new DiseaseController();
        check("disease: saved with NEW specialty", diseases.saveDisease(0, "Zz Fever " + STAMP, "high temperature", "", "Test disease", "", "zz test infectious").isSuccess());
        check("disease: duplicate name -> record already exists", diseases.saveDisease(0, "zz fever " + STAMP, "x y z", "", "abc", "", "")
                .getFieldErrors().getOrDefault("name", "").contains("already exists"));
        check("home cards admin", new HomeController().loadCards().getData().size() == 6);

        // ---------- Doctor: profile (new specialty) + schedule ----------
        check("doctor signs in", auth.signIn(doctorEmail, PASS).isSuccess());
        DoctorProfileController doctorProfile = new DoctorProfileController();
        check("doctor profile: empty form at first", !doctorProfile.loadMyProfile().getData().isComplete());
        Result<DoctorProfile> badProfile = doctorProfile.saveProfile("", "", "70", "", "", "12", "-5");
        check("doctor profile: 7 field errors", badProfile.getFieldErrors().size() == 7);
        check("doctor profile: saved with NEW specialty", doctorProfile.saveProfile("zz sports  medicine", "MBBS", "5", "Clinic Road", "zzcity",
                "0300-1234567", "1500").isSuccess());
        long doctorId = SessionContext.userId();
        ScheduleController schedule = new ScheduleController();
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        check("schedule: uneven window rejected", !schedule.addWindow(tomorrow, LocalTime.of(9, 0), LocalTime.of(10, 15), "30", true).isSuccess());
        check("schedule: past date rejected", !schedule.addWindow(LocalDate.now().minusDays(1), LocalTime.of(9, 0), LocalTime.of(10, 0), "30", true).isSuccess());
        check("schedule: duration text rejected", !schedule.addWindow(tomorrow, LocalTime.of(9, 0), LocalTime.of(10, 0), "abc", true).isSuccess());
        check("schedule: duration below 10 rejected", !schedule.addWindow(tomorrow, LocalTime.of(9, 0), LocalTime.of(10, 0), "5", true).isSuccess());
        check("schedule: before clinic opening rejected", !schedule.addWindow(tomorrow, LocalTime.of(7, 45), LocalTime.of(8, 45), "30", true).isSuccess());
        check("schedule: after clinic closing rejected", !schedule.addWindow(tomorrow, LocalTime.of(19, 15), LocalTime.of(20, 15), "30", true).isSuccess());
        Result<Integer> window = schedule.addWindow(tomorrow, LocalTime.of(9, 0), LocalTime.of(11, 0), "30", true);
        check("schedule: 09:00-11:00 / 30 = 4 slots", window.isSuccess() && window.getData() == 4);
        check("schedule: overlap refused", !schedule.addWindow(tomorrow, LocalTime.of(10, 0), LocalTime.of(12, 0), "30", true).isSuccess());

        // ---------- Patient: profile, search doctor, book, pay ----------
        check("patient signs in", auth.signIn(patientEmail, PASS).isSuccess());
        long patientId = SessionContext.userId();
        PatientProfileController patientProfile = new PatientProfileController();
        check("patient profile: future DOB rejected", patientProfile.saveProfile("Zz Patient", "03001234567", LocalDate.now().plusDays(2),
                "House 1", "zzcity").getFieldErrors().containsKey("dob"));
        check("patient profile: saved", patientProfile.saveProfile("Zz Patient", "0301-7654321", LocalDate.of(2001, 1, 1), "House 1", "Zzcity").isSuccess());
        SearchDoctorController search = new SearchDoctorController();
        long specialtyId = 0;
        for (LookupItem s : search.loadSpecialties().getData()) if (s.getName().equals("Zz Sports Medicine")) specialtyId = s.getId();
        check("dynamic dropdown: doctor's NEW specialty appears in Search Doctor", specialtyId > 0);
        List<DoctorProfile> found = search.searchDoctors(specialtyId, "Zzcity", "", "", true).getData();
        check("search doctor: finds the doctor by specialty + city", found.size() == 1 && found.get(0).getUserId() == doctorId);
        List<DoctorProfile> byCityOnly = search.searchDoctors(0, "Zzcity", "", "", false).getData();
        check("search doctor: city alone is enough", byCityOnly.size() == 1 && byCityOnly.get(0).getUserId() == doctorId);
        List<DoctorProfile> bySpecialtyOnly = search.searchDoctors(specialtyId, "", "", "", false).getData();
        check("search doctor: specialty alone is enough", bySpecialtyOnly.size() == 1);
        List<DoctorProfile> everyone = search.searchDoctors(0, "", "", "", false).getData();
        check("search doctor: no filter lists every doctor", everyone.size() >= 1
                && everyone.stream().anyMatch(d -> d.getUserId() == doctorId));
        check("search doctor: invalid fee rejected", search.searchDoctors(0, "", "", "abc", false).getFieldErrors().containsKey("fee"));
        check("search doctor: nothing found message", search.searchDoctors(specialtyId, "", "Nobody", "", false).getData().isEmpty());
        AppointmentController appointments = new AppointmentController();
        Result<Long> blankAppointment = appointments.bookSlot(0, "ONLINE", "");
        check("book: empty form is rejected with field feedback", !blankAppointment.isSuccess()
                && blankAppointment.getFieldErrors().containsKey("slot"));
        List<ScheduleSlot> free = appointments.loadFreeSlots(doctorId, specialtyId).getData();
        check("book: free slots listed", free.size() == 4);
        long tomorrowSlot = 0;
        long concurrentSlot = 0;
        long anotherTimeSlot = 0;
        long diagnosisSlot = 0;
        for (ScheduleSlot s : free) {
            if (s.getDate().equals(tomorrow)) {
                if (tomorrowSlot == 0) tomorrowSlot = s.getId();
                else if (concurrentSlot == 0) concurrentSlot = s.getId();
                else if (anotherTimeSlot == 0) anotherTimeSlot = s.getId();
                else if (diagnosisSlot == 0) diagnosisSlot = s.getId();
            }
        }
        Result<Long> booked = appointments.bookSlot(tomorrowSlot, "ONLINE", "headache");
        check("book: appointment confirmed", booked.isSuccess());
        check("book: same slot again -> no longer available", appointments.bookSlot(tomorrowSlot, "ONLINE", "").getMessage().contains("no longer available"));
        check("book: another patient can book a different time slot",
                Appointment.book(secondPatientId, anotherTimeSlot, "PHYSICAL", "different time") > 0);
        Result<Long> diagnosisBooking = appointments.bookSlot(diagnosisSlot, "ONLINE", "e2e diagnosis");
        check("book: another distinct slot can be booked for online diagnosis", diagnosisBooking.isSuccess());

        // Two distinct patients hit the same slot together. The transaction lock and DB unique key must allow one only.
        final long racedSlotId = concurrentSlot;
        CountDownLatch readyToRace = new CountDownLatch(2);
        CountDownLatch startRace = new CountDownLatch(1);
        ExecutorService racers = Executors.newFixedThreadPool(2);
        try {
            Future<Long> firstRace = racers.submit(() -> {
                readyToRace.countDown();
                if (!startRace.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Race start timed out");
                return Appointment.book(patientId, racedSlotId, "PHYSICAL", "concurrency check");
            });
            Future<Long> secondRace = racers.submit(() -> {
                readyToRace.countDown();
                if (!startRace.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Race start timed out");
                return Appointment.book(secondPatientId, racedSlotId, "PHYSICAL", "concurrency check");
            });
            boolean bothReady = readyToRace.await(5, TimeUnit.SECONDS);
            startRace.countDown();
            long firstRaceId = firstRace.get(10, TimeUnit.SECONDS);
            long secondRaceId = secondRace.get(10, TimeUnit.SECONDS);
            check("book: simultaneous requests for one slot have exactly one winner",
                    bothReady && ((firstRaceId > 0) != (secondRaceId > 0)));
            try (Connection c = DatabaseConnection.open();
                 PreparedStatement q = c.prepareStatement("SELECT COUNT(*) FROM doctor_appointment "
                         + "WHERE schedule_id = ? AND appointment_status IN ('CONFIRMED','COMPLETED')")) {
                q.setLong(1, racedSlotId);
                try (ResultSet rows = q.executeQuery()) {
                    rows.next();
                    check("book: database contains one active booking for the raced slot", rows.getInt(1) == 1);
                }
            }
        } finally {
            startRace.countDown();
            racers.shutdownNow();
        }
        PaymentController payments = new PaymentController();
        String key = BillItem.APPOINTMENT + "-" + booked.getData();
        java.util.List<pulse.common.model.LookupItem> methods = payments.loadMethods().getData();
        check("payment: methods come from the database, including Cash (demo)", methods != null
                && methods.stream().anyMatch(m -> PaymentController.CASH_DEMO.equals(m.getName())));
        Result<pulse.rayan.model.Payment> blankPayment = payments.payItem("", 0, "");
        check("payment: empty form is rejected without an exception", !blankPayment.isSuccess()
                && blankPayment.getFieldErrors().containsKey("item") && blankPayment.getFieldErrors().containsKey("method"));
        long methodA = 0;
        long methodB = 0;
        for (LookupItem method : methods) {
            if (PaymentController.CASH_DEMO.equals(method.getName())) continue;
            if (methodA == 0) methodA = method.getId();
            else if (methodB == 0) methodB = method.getId();
        }
        check("payment: missing method rejected", payments.payItem(key, 0, "03001234567").getFieldErrors().containsKey("method"));
        check("payment: unknown method rejected", payments.payItem(key, 999999, "03001234567").getFieldErrors().containsKey("method"));
        check("payment: demo decline (0000)", payments.payItem(key, methodA, "0300-1230000").getMessage().contains("failed"));
        check("payment: success with receipt", payments.payItem(key, methodB, "0300-1234567").isSuccess());
        check("payment: cannot pay twice", payments.payItem(key, methodB, "0300-1234567").getMessage().contains("already paid"));

        // ---------- Patient: lab test search + booking ----------
        SearchLabTestController labSearch = new SearchLabTestController();
        List<LabTest> tests = labSearch.searchTests("Zz Vitamin", 0, labId, "").getData();
        check("search lab test: found by name + lab", tests.size() == 1);
        List<LabTest> allAvailableTests = labSearch.searchTests("", 0, 0, "").getData();
        check("search lab test: all blank filters list available tests", allAvailableTests.stream().anyMatch(t -> t.getId() == tests.get(0).getId()));
        Result<List<LabTest>> noMatchingTests = labSearch.searchTests("Zz No Such Test " + STAMP, 0, 0, "");
        check("search lab test: empty results return a clear no-match message", noMatchingTests.isSuccess()
                && noMatchingTests.getData().isEmpty() && noMatchingTests.getMessage().contains("No lab tests found"));
        check("search lab test: invalid characters rejected", !labSearch.searchTests("<b>", 0, 0, "").isSuccess());
        check("lab booking: blank date and time show field errors", labSearch.bookTest(tests.get(0).getId(), null, null)
                .getFieldErrors().containsKey("date") && labSearch.bookTest(tests.get(0).getId(), null, null).getFieldErrors().containsKey("time"));
        check("lab booking: 07:59 rejected", labSearch.bookTest(tests.get(0).getId(), tomorrow, LocalTime.of(7, 59)).getFieldErrors().containsKey("time"));
        check("lab booking: 20:00 closing boundary rejected", labSearch.bookTest(tests.get(0).getId(), tomorrow, LocalTime.of(20, 0)).getFieldErrors().containsKey("time"));
        check("lab booking: after-hours rejected", labSearch.bookTest(tests.get(0).getId(), tomorrow, LocalTime.of(22, 0)).getFieldErrors().containsKey("time"));
        Result<Long> openingBoundary = labSearch.bookTest(tests.get(0).getId(), tomorrow.plusDays(1), LocalTime.of(8, 0));
        check("lab booking: 08:00 opening boundary accepted", openingBoundary.isSuccess());
        if (openingBoundary.isSuccess()) deleteLabBooking(openingBoundary.getData());
        Result<Long> lastMinute = labSearch.bookTest(tests.get(0).getId(), tomorrow.plusDays(2), LocalTime.of(19, 59));
        check("lab booking: 19:59 last open minute accepted", lastMinute.isSuccess());
        if (lastMinute.isSuccess()) deleteLabBooking(lastMinute.getData());
        check("lab booking: time already passed today rejected", !labSearch.bookTest(tests.get(0).getId(), LocalDate.now(), LocalTime.of(8, 0)).isSuccess());
        Result<Long> labBooking = labSearch.bookTest(tests.get(0).getId(), tomorrow, LocalTime.of(9, 0));
        check("lab booking: booked for tomorrow", labBooking.isSuccess());
        check("lab booking: same test same day refused", !labSearch.bookTest(tests.get(0).getId(), tomorrow, LocalTime.of(10, 0)).isSuccess());
        long cashMethodId = 0;
        for (LookupItem method : methods) if (PaymentController.CASH_DEMO.equals(method.getName())) cashMethodId = method.getId();
        Result<pulse.rayan.model.Payment> cashPayment = payments.payItem(BillItem.LAB_TEST + "-" + labBooking.getData(), cashMethodId, "");
        check("payment: cash demo needs no wallet number and creates a receipt", cashPayment.isSuccess()
                && cashPayment.getData().getStatus().equals("SUCCESS")
                && cashPayment.getMessage().contains("demo only"));
        check("home cards patient", new HomeController().loadCards().getData().size() == 4);

        // ---------- Technician: upload ----------
        check("technician signs in", auth.signIn(techEmail, PASS).isSuccess());
        UploadLabResultController upload = new UploadLabResultController();
        check("upload: waiting list has the booking", !upload.loadWaitingForMyLab().getData().isEmpty());
        check("upload: unknown patient", !upload.findRecords("999999").isSuccess());
        List<LabTestRecord> records = upload.findRecords(String.valueOf(patientId)).getData();
        check("upload: patient record found", records.size() == 1);
        Path fake = Files.createTempFile("zz-report", ".pdf");
        Files.write(fake, new byte[] { 0x4D, 0x5A, 1, 2, 3 });
        check("upload: fake PDF (wrong signature) rejected", upload.uploadResult(String.valueOf(patientId), records.get(0).getId(), LocalDate.now(), fake)
                .getFieldErrors().containsKey("file"));
        Files.write(fake, "%PDF-1.4\n% e2e test report\n".getBytes());
        // the record is for tomorrow, so a report dated today is before the test date
        check("upload: report before test date rejected", upload.uploadResult(String.valueOf(patientId), records.get(0).getId(), LocalDate.now(), fake)
                .getFieldErrors().containsKey("reportDate"));
        try (Connection c = DatabaseConnection.open();
             PreparedStatement move = c.prepareStatement("UPDATE lab_test_record SET appointment_date = CURDATE() WHERE record_id = ?")) {
            move.setLong(1, records.get(0).getId());
            move.executeUpdate();
        }
        check("upload: real PDF uploaded", upload.uploadResult(String.valueOf(patientId), records.get(0).getId(), LocalDate.now(), fake).isSuccess());
        Files.deleteIfExists(fake);

        // ---------- View lab results: patient, allowed doctor, other doctor ----------
        auth.signIn(patientEmail, PASS);
        ViewLabResultsController view = new ViewLabResultsController();
        List<LabResult> mine = view.loadResults(0).getData();
        check("view results: patient sees own report", mine.size() == 1);
        check("view results: report opens with bytes", view.openReport(mine.get(0).getId()).getData().getContent().length > 0);
        auth.signIn(doctorEmail, PASS);
        check("view results: doctor of the patient allowed", view.loadResults(patientId).isSuccess());
        auth.signIn(otherDoctorEmail, PASS);
        check("view results: other doctor denied", !view.loadResults(patientId).isSuccess());
        check("view results: other doctor cannot open report", !view.openReport(mine.get(0).getId()).isSuccess());

        // ---------- Online Diagnosis ----------
        auth.signIn(doctorEmail, PASS);
        // Turn this isolated test appointment into a same-day visit so diagnosis can be tested at any time of day.
        // The production schedule rules remain unchanged; this only adjusts the temporary e2e fixture.
        try (Connection c = DatabaseConnection.open();
             PreparedStatement move = c.prepareStatement("UPDATE doctor_schedule SET slot_date = ? WHERE schedule_id = ?")) {
            move.setDate(1, java.sql.Date.valueOf(LocalDate.now()));
            move.setLong(2, diagnosisSlot);
            move.executeUpdate();
        }
        Result<Long> bookedToday = diagnosisBooking;
        OnlineDiagnosisController diagnosis = new OnlineDiagnosisController();
        check("diagnosis: online appointments listed", diagnosis.loadMyOnlineAppointments().getData().size() == (bookedToday != null ? 2 : 1));
        check("diagnosis: future day refused", diagnosis.saveConsultation(booked.getData(), true, "headache", "migraine", "", 0, "", "")
                .getMessage().contains("not arrived"));
        if (bookedToday != null) {
            long diseaseId = diagnosis.loadDiseases().getData().get(0).getId();
            check("diagnosis: medicine without directions rejected", diagnosis.saveConsultation(bookedToday.getData(), true, "fever", "flu", "",
                    diseaseId, "Paracetamol", "").getFieldErrors().containsKey("instructions"));
            check("diagnosis: patient absent -> incomplete", diagnosis.saveConsultation(bookedToday.getData(), false, "", "", "", 0, "", "").isSuccess());
            check("diagnosis: completed with prescription", diagnosis.saveConsultation(bookedToday.getData(), true, "fever and cough",
                    "Seasonal flu", "Rest", diseaseId, "Paracetamol 500mg", "1 tablet twice a day").isSuccess());
            check("diagnosis: completed twice refused", !diagnosis.saveConsultation(bookedToday.getData(), true, "x y z", "x y z", "", 0, "", "").isSuccess());
            auth.signIn(patientEmail, PASS);
            List<Consultation> history = diagnosis.loadHistory().getData();
            check("history: patient sees prescription", history.size() == 1 && history.get(0).getMedicine().startsWith("Paracetamol"));
            auth.signIn(doctorEmail, PASS);
        }
        check("home cards doctor", new HomeController().loadCards().getData().size() == 4);

        // ---------- Cancel appointment ----------
        auth.signIn(otherDoctorEmail, PASS);
        check("cancel: not your appointment", !appointments.cancelAppointment(booked.getData()).isSuccess());
        auth.signIn(patientEmail, PASS);
        check("cancel: patient cancels", appointments.cancelAppointment(booked.getData()).isSuccess());
        check("cancel: slot free again", appointments.loadFreeSlots(doctorId, 0).getData().stream().anyMatch(s -> s.getDate().equals(tomorrow)));
        check("cancel: payment refunded", payments.loadHistory().getData().stream().anyMatch(p -> "REFUNDED".equals(p.getStatus())));

        // ---------- role protection ----------
        check("role check: patient cannot manage accounts", !accounts.search("", null).isSuccess());
        check("role check: patient cannot save disease", !diseases.saveDisease(0, "Zz Hack", "a b c", "", "a b c", "", "").isSuccess());
    }

    /** Deletes every row this check created (children first). Existing data is not touched. */
    private static void cleanUp() throws Exception {
        String users = "SELECT user_id FROM user_account WHERE email LIKE 'e2e-%@pulse.test'";
        String[] statements = {
            "DELETE FROM consultation_disease WHERE consultation_id IN (SELECT c.consultation_id FROM consultation c JOIN doctor_appointment a ON a.appointment_id = c.appointment_id WHERE a.patient_id IN (" + users + "))",
            "DELETE FROM prescription WHERE consultation_id IN (SELECT c.consultation_id FROM consultation c JOIN doctor_appointment a ON a.appointment_id = c.appointment_id WHERE a.patient_id IN (" + users + "))",
            "DELETE FROM consultation WHERE appointment_id IN (SELECT appointment_id FROM doctor_appointment WHERE patient_id IN (" + users + "))",
            "DELETE FROM payment WHERE patient_id IN (" + users + ")",
            "DELETE FROM lab_test_result WHERE record_id IN (SELECT record_id FROM lab_test_record WHERE patient_id IN (" + users + "))",
            "DELETE FROM lab_test_record WHERE patient_id IN (" + users + ")",
            "DELETE FROM doctor_appointment WHERE patient_id IN (" + users + ")",
            "DELETE FROM doctor_schedule WHERE doctor_id IN (" + users + ")",
            "DELETE FROM account_change_log WHERE admin_id IN (" + users + ") OR target_user_id IN (" + users + ")",
            "DELETE FROM lab_technician_profile WHERE user_id IN (" + users + ")",
            "DELETE FROM lab_test WHERE test_name LIKE 'Zz %'",
            "DELETE FROM laboratory WHERE lab_name LIKE 'Zz %'",
            "DELETE FROM disease WHERE disease_name LIKE 'Zz %'",
            "DELETE FROM doctor_profile WHERE user_id IN (" + users + ")",
            "DELETE FROM patient_profile WHERE user_id IN (" + users + ")",
            "DELETE FROM user_account WHERE email LIKE 'e2e-%@pulse.test'",
            "DELETE FROM location WHERE city = 'Zzcity'",
            "DELETE FROM specialty WHERE specialty_name LIKE 'Zz %'",
            "DELETE FROM test_category WHERE category_name LIKE 'Zz %'"
        };
        List<String> problems = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open()) {
            for (String sql : statements) {
                // MySQL cannot delete from a table it reads in a sub-query, so user ids are read first
                String ready = sql;
                if (sql.contains(users)) {
                    StringBuilder ids = new StringBuilder("0");
                    try (PreparedStatement q = connection.prepareStatement(users); ResultSet r = q.executeQuery()) {
                        while (r.next()) ids.append(',').append(r.getLong(1));
                    }
                    ready = sql.replace(users, ids.toString());
                }
                try (PreparedStatement statement = connection.prepareStatement(ready)) {
                    statement.executeUpdate();
                } catch (Exception exception) {
                    problems.add(exception.getMessage());
                }
            }
        }
        System.out.println(problems.isEmpty() ? "Test rows removed; existing data untouched." : "Clean-up problems: " + problems);
    }

    private static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("  ok    " + name); }
        else { failed++; System.out.println("  FAIL  " + name); }
    }

    private static void deleteLabBooking(long recordId) throws Exception {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement delete = connection.prepareStatement("DELETE FROM lab_test_record WHERE record_id = ?")) {
            delete.setLong(1, recordId);
            delete.executeUpdate();
        }
    }
}
