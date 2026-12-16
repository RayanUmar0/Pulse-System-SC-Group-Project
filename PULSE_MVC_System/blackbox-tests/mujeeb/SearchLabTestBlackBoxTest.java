package pulse.blackbox.mujeeb;

import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import pulse.common.auth.controller.AuthController;
import pulse.common.model.LookupItem;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.mujeeb.controller.LabCatalogueController;
import pulse.mujeeb.controller.SearchLabTestController;
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.Laboratory;

/**
 * Mujeeb - BLACK BOX TEST of ONE SCREEN: "Search Lab Tests" (Patient).
 *
 * Screen ke inputs: Test name, Category, Laboratory, City, Test date, Test time, aur "Book" button.
 * Techniques (Lecture 29):
 *   EP  = Equivalence Partitioning  (valid / invalid classes)
 *   BVA = Boundary Value Analysis   (limit ke bilkul aas paas ki values)
 *   DT  = Decision Table            (kai conditions mil kar result tay karti hain)
 *
 * Har test asal SearchLabTestController + MySQL ke through chalta hai, bilkul jaise screen ka button.
 * Test data ka naam "Zz Bb ..." / "bb-...@pulse.test" hota hai aur aakhir mein delete ho jata hai.
 */
public final class SearchLabTestBlackBoxTest {
    private static final String STAMP = String.valueOf(System.currentTimeMillis() % 100000);
    private static final char[] PASS = "secret123".toCharArray();

    private SearchLabTestBlackBoxTest() { }

    public static void main(String[] args) throws Exception {
        BlackBox box = new BlackBox("Black Box Test: Search Lab Tests screen (Mujeeb)");
        try {
            run(box);
        } finally {
            SessionContext.signOut();
            BlackBox.cleanUp();
        }
        box.writeMarkdown(Paths.get("blackbox-tests/mujeeb/RESULTS_SEARCH_LAB_TEST.md"));
        if (box.getFailed() > 0) System.exit(1);
    }

    private static void run(BlackBox box) throws Exception {
        AuthController auth = new AuthController();

        // ---------- Test data (setup): 1 admin, 1 patient, 2 labs, 3 tests ----------
        String adminEmail = "bb-admin" + STAMP + "@pulse.test";
        String patientEmail = "bb-patient" + STAMP + "@pulse.test";
        User.insertAccount("Zz Bb Admin", adminEmail, PasswordHasher.hash(PASS), Role.ADMIN, 0);
        auth.signIn(adminEmail, PASS);
        LabCatalogueController catalogue = new LabCatalogueController();
        catalogue.saveLaboratory(0, "Zz Bb Open Lab " + STAMP, "Street 1", "Zzbbcity", "0300-1112222");
        catalogue.saveLaboratory(0, "Zz Bb Closed Lab " + STAMP, "Street 2", "Zzbbcity", "0300-1113333");
        long openLab = labId("Zz Bb Open Lab " + STAMP, catalogue);
        long closedLab = labId("Zz Bb Closed Lab " + STAMP, catalogue);
        catalogue.saveTest(0, openLab, "Zz Bb Cbc " + STAMP, "Zz Bb Category", "500", "", true);
        catalogue.saveTest(0, openLab, "Zz Bb Sugar " + STAMP, "Zz Bb Category", "300", "Fast 8 hours", false); // unavailable
        catalogue.saveTest(0, closedLab, "Zz Bb Xray " + STAMP, "Zz Bb Category", "900", "", true);
        long cbc = testId("Zz Bb Cbc " + STAMP, catalogue);
        long sugar = testId("Zz Bb Sugar " + STAMP, catalogue);
        long xray = testId("Zz Bb Xray " + STAMP, catalogue);
        catalogue.setLaboratoryActive(closedLab, false); // ab is lab ke tests patient ko nazar nahi aane chahiyein
        long category = 0;
        for (LookupItem c : catalogue.loadCategories().getData()) if (c.getName().equals("Zz Bb Category")) category = c.getId();

        auth.register("Zz Bb Patient", patientEmail, PASS, PASS, Role.PATIENT);
        auth.signIn(patientEmail, PASS);
        SearchLabTestController screen = new SearchLabTestController();
        LocalDate today = LocalDate.now();

        // =====================================================================
        // PART A - Test name box: Equivalence Partitioning
        //   Valid classes : khaali (sab tests), sahi naam, chhote/bare huroof
        //   Invalid class : HTML / special characters jaise < > ;
        // =====================================================================
        Result<List<LabTest>> r;
        r = screen.searchTests("", 0, openLab, "");
        box.expectTrue("SLT-01", "EP valid (blank)", "name = \"\" , lab = Open Lab", "All tests of the lab listed (2)",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 2);
        r = screen.searchTests("Zz Bb Cbc", 0, 0, "");
        box.expectTrue("SLT-02", "EP valid (exact name)", "name = \"Zz Bb Cbc\"", "1 test found", BlackBox.actual(r),
                r.isSuccess() && r.getData().size() == 1);
        r = screen.searchTests("zz bb cbc", 0, 0, "");
        box.expectTrue("SLT-03", "EP valid (lower case)", "name = \"zz bb cbc\"", "1 test found (search ignores case)",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 1);
        r = screen.searchTests("Bb Cb", 0, 0, "");
        box.expectTrue("SLT-04", "EP valid (part of name)", "name = \"Bb Cb\"", "1 test found (partial match)",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 1);
        r = screen.searchTests("Zz Nothing Like This", 0, 0, "");
        box.expectTrue("SLT-05", "EP valid (no match)", "name = \"Zz Nothing Like This\"",
                "Success, 0 rows, message 'No lab tests found...'", BlackBox.actual(r),
                r.isSuccess() && r.getData().isEmpty() && r.getMessage().startsWith("No lab tests found"));
        box.expectFieldError("SLT-06", "EP invalid (HTML)", "name = \"<b>\"", "Red error under Test name",
                screen.searchTests("<b>", 0, 0, ""), "name");
        box.expectFieldError("SLT-07", "EP invalid (special chars)", "name = \"cbc; DROP TABLE\"", "Red error under Test name",
                screen.searchTests("cbc; DROP TABLE", 0, 0, ""), "name");
        r = screen.searchTests("    ", 0, openLab, "");
        box.expectTrue("SLT-08", "EP valid (only spaces)", "name = \"    \" , lab = Open Lab", "Treated as blank, 2 tests",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 2);

        // ---------- Test name length: Boundary Value Analysis (max = 80) ----------
        box.expectOk("SLT-09", "BVA (max-1 = 79)", "name = 79 letters", "Accepted (0 rows)",
                screen.searchTests("a".repeat(79), 0, 0, ""));
        box.expectOk("SLT-10", "BVA (max = 80)", "name = 80 letters", "Accepted (0 rows)",
                screen.searchTests("a".repeat(80), 0, 0, ""));
        box.expectFieldError("SLT-11", "BVA (max+1 = 81)", "name = 81 letters", "Error 'at most 80 characters'",
                screen.searchTests("a".repeat(81), 0, 0, ""), "name");

        // ---------- Dropdown filters: Equivalence Partitioning ----------
        r = screen.searchTests("", category, 0, "");
        box.expectTrue("SLT-12", "EP valid (category)", "category = Zz Bb Category", "2 tests (closed lab test hidden)",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 2);
        r = screen.searchTests("", 0, 0, "Zzbbcity");
        box.expectTrue("SLT-13", "EP valid (city)", "city = Zzbbcity", "2 tests of the active lab only",
                BlackBox.actual(r), r.isSuccess() && r.getData().size() == 2);
        r = screen.searchTests("", 0, 0, "Zz City That Does Not Exist");
        box.expectTrue("SLT-14", "EP (city with no labs)", "city = unknown city", "Success, 0 rows", BlackBox.actual(r),
                r.isSuccess() && r.getData().isEmpty());
        r = screen.searchTests("Zz Bb Xray", 0, 0, "");
        box.expectTrue("SLT-15", "EP (deactivated lab)", "name = \"Zz Bb Xray\" (lab deactivated)", "0 rows (hidden from patients)",
                BlackBox.actual(r), r.isSuccess() && r.getData().isEmpty());
        r = screen.searchTests("Zz Bb Cbc", category, openLab, "Zzbbcity");
        box.expectTrue("SLT-16", "EP (all filters together)", "name + category + lab + city", "1 test", BlackBox.actual(r),
                r.isSuccess() && r.getData().size() == 1);

        // =====================================================================
        // PART B - Book: Test date, Boundary Value Analysis
        //   Rule: today .. today + 1 year
        // =====================================================================
        LocalTime nine = LocalTime.of(9, 0);
        box.expectFieldError("SLT-17", "BVA (min-1)", "date = yesterday", "Error 'cannot be in the past'",
                screen.bookTest(cbc, today.minusDays(1), nine), "date");
        // aaj ki date par 19:59 tabhi valid hai jab abhi 19:59 nahi baje
        Result<Long> todayBooking = screen.bookTest(cbc, today, LocalTime.of(19, 59));
        if (LocalTime.now().isBefore(LocalTime.of(19, 59))) {
            box.expectOk("SLT-18", "BVA (min = today)", "date = today, time 19:59", "Booked", todayBooking);
        } else {
            box.expectFieldError("SLT-18", "BVA (min = today, late run)", "date = today, time 19:59 (run after 19:59)",
                    "Error 'time has already passed'", todayBooking, "time");
        }
        box.expectOk("SLT-19", "BVA (max = today+1 year)", "date = today + 1 year", "Booked",
                screen.bookTest(cbc, today.plusYears(1), nine));
        box.expectFieldError("SLT-20", "BVA (max+1)", "date = today + 1 year + 1 day", "Error 'must be within one year'",
                screen.bookTest(cbc, today.plusYears(1).plusDays(1), nine), "date");
        box.expectFieldError("SLT-21", "EP invalid (empty)", "date = not chosen", "Error 'Test date is required'",
                screen.bookTest(cbc, null, nine), "date");

        // =====================================================================
        // PART C - Book: Test time, Boundary Value Analysis
        //   Rule: lab hours 08:00 .. 19:59 (lab 20:00 par band hoti hai)
        //   Har valid case alag din par, taake "same din dobara" wala rule beech mein na aaye.
        // =====================================================================
        box.expectFieldError("SLT-22", "BVA (min-1)", "time = 07:59", "Error 'open from 08:00 to 20:00'",
                screen.bookTest(cbc, today.plusDays(2), LocalTime.of(7, 59)), "time");
        box.expectOk("SLT-23", "BVA (min)", "time = 08:00", "Booked",
                screen.bookTest(cbc, today.plusDays(2), LocalTime.of(8, 0)));
        box.expectOk("SLT-24", "BVA (min+1)", "time = 08:01", "Booked",
                screen.bookTest(cbc, today.plusDays(3), LocalTime.of(8, 1)));
        box.expectOk("SLT-25", "BVA (max-1)", "time = 19:59", "Booked",
                screen.bookTest(cbc, today.plusDays(4), LocalTime.of(19, 59)));
        box.expectFieldError("SLT-26", "BVA (max = closing)", "time = 20:00", "Error (lab is closed at 20:00)",
                screen.bookTest(cbc, today.plusDays(5), LocalTime.of(20, 0)), "time");
        box.expectFieldError("SLT-27", "BVA (max+1)", "time = 20:01", "Error 'open from 08:00 to 20:00'",
                screen.bookTest(cbc, today.plusDays(5), LocalTime.of(20, 1)), "time");
        box.expectFieldError("SLT-28", "EP invalid (empty)", "time = not chosen", "Error 'Test time is required'",
                screen.bookTest(cbc, today.plusDays(5), null), "time");
        Result<Long> both = screen.bookTest(cbc, today.minusDays(1), LocalTime.of(22, 0));
        box.expectTrue("SLT-29", "EP (two invalid inputs)", "date = yesterday, time = 22:00", "Both date and time errors shown",
                BlackBox.actual(both), both.getFieldErrors().containsKey("date") && both.getFieldErrors().containsKey("time"));

        // =====================================================================
        // PART D - Booking rules: Decision Table
        //   C1 test selected?  C2 test available?  C3 lab active?  C4 already booked same day?  C5 role = patient?
        // =====================================================================
        LocalDate day = today.plusDays(10);
        box.expectOk("SLT-30", "DT rule 1 (Y,Y,Y,N,Y)", "CBC, day+10 09:00", "Booked",
                screen.bookTest(cbc, day, nine));
        box.expectRefused("SLT-31", "DT rule 2 (Y,Y,Y,Y,Y)", "CBC again, day+10 11:00", "Refused 'You already booked'",
                screen.bookTest(cbc, day, LocalTime.of(11, 0)), "already booked");
        box.expectOk("SLT-32", "DT rule 3 (same test, other day)", "CBC, day+11 09:00", "Booked",
                screen.bookTest(cbc, day.plusDays(1), nine));
        box.expectRefused("SLT-33", "DT rule 4 (Y,N,Y,-,Y)", "Sugar (unavailable)", "Refused 'currently unavailable'",
                screen.bookTest(sugar, day, nine), "currently unavailable");
        box.expectRefused("SLT-34", "DT rule 5 (Y,Y,N,-,Y)", "X-ray (lab deactivated)", "Refused 'currently unavailable'",
                screen.bookTest(xray, day, nine), "currently unavailable");
        box.expectRefused("SLT-35", "DT rule 6 (N,-,-,-,Y)", "no test selected (id 0)", "Refused 'Select a lab test'",
                screen.bookTest(0, day, nine), "Select a lab test");
        box.expectRefused("SLT-36", "DT rule 7 (test deleted)", "test id 999999999", "Refused 'no longer exists'",
                screen.bookTest(999999999L, day, nine), "no longer exists");
        auth.signIn(adminEmail, PASS);
        box.expectRefused("SLT-37", "DT rule 8 (role = admin)", "admin clicks Book", "Refused (not allowed)",
                screen.bookTest(cbc, day.plusDays(2), nine), "");
        auth.signIn(patientEmail, PASS);

        // ---------- My bookings list (output check) ----------
        int bookings = screen.loadMyBookings().getData().size();
        int expected = LocalTime.now().isBefore(LocalTime.of(19, 59)) ? 7 : 6;
        box.expectTrue("SLT-38", "Output check", "My bookings list", expected + " bookings saved in DB",
                bookings + " bookings", bookings == expected);
    }

    private static long labId(String name, LabCatalogueController catalogue) {
        for (Laboratory l : catalogue.loadLaboratories().getData()) if (l.getName().equals(name)) return l.getId();
        throw new IllegalStateException("Setup failed: laboratory not created: " + name);
    }

    private static long testId(String name, LabCatalogueController catalogue) {
        for (LabTest t : catalogue.loadTests().getData()) if (t.getTestName().equals(name)) return t.getId();
        throw new IllegalStateException("Setup failed: lab test not created: " + name);
    }
}
