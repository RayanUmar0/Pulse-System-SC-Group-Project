package pulse.common.validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pulse.mujeeb.controller.UploadLabResultController;
import pulse.mujeeb.controller.SearchLabTestController;
import pulse.rayan.controller.ScheduleController;

/** ./test.sh : small main-based tests for every Validator rule and the slot-splitting logic. */
public final class ValidatorTest {
    private static int passed = 0;
    private static int failed = 0;

    private ValidatorTest() { }

    public static void main(String[] args) {
        // names
        check("name ok", Validator.requireName("Ali Raza", "n", "Name", errors()) != null);
        check("name with apostrophe", Validator.requireName("D'Souza", "n", "Name", errors()) != null);
        check("name digits rejected", Validator.requireName("Ali2", "n", "Name", errors()) == null);
        check("name too short", Validator.requireName("A", "n", "Name", errors()) == null);
        check("name blank", Validator.requireName("   ", "n", "Name", errors()) == null);
        // email
        check("email ok + lower case", "ali@example.com".equals(Validator.requireEmail(" Ali@Example.com ", "e", errors())));
        check("email no @", Validator.requireEmail("ali.example.com", "e", errors()) == null);
        check("email too long", Validator.requireEmail("a".repeat(140) + "@example.com", "e", errors()) == null);
        // password
        check("password ok", Validator.passwordProblem("secret123".toCharArray()) == null);
        check("password short", Validator.passwordProblem("abc12".toCharArray()) != null);
        check("password no digit", Validator.passwordProblem("abcdefgh".toCharArray()) != null);
        check("password space", Validator.passwordProblem("abc 12345".toCharArray()) != null);
        Map<String, String> e = errors();
        check("password confirm mismatch", !Validator.requirePassword("secret123".toCharArray(), "secret124".toCharArray(), "p", "c", e)
                && e.containsKey("c"));
        // phone
        check("phone with dash", "03001234567".equals(Validator.requirePhone("0300-1234567", "p", errors())));
        check("phone plain", "03211234567".equals(Validator.requirePhone("03211234567", "p", errors())));
        check("phone wrong start", Validator.requirePhone("04001234567", "p", errors()) == null);
        check("phone short", Validator.requirePhone("0300123456", "p", errors()) == null);
        // money
        check("money ok", new BigDecimal("1500.00").equals(Validator.requireMoney("1500", "m", "Fee", errors())));
        check("money zero", Validator.requireMoney("0", "m", "Fee", errors()) == null);
        check("money negative", Validator.requireMoney("-5", "m", "Fee", errors()) == null);
        check("money 3 decimals", Validator.requireMoney("10.555", "m", "Fee", errors()) == null);
        check("money too big", Validator.requireMoney("2000000", "m", "Fee", errors()) == null);
        check("money text", Validator.requireMoney("abc", "m", "Fee", errors()) == null);
        // whole numbers
        check("experience ok", Integer.valueOf(5).equals(Validator.requireWholeNumber("5", "x", "Experience", 0, 60, errors())));
        check("experience 61", Validator.requireWholeNumber("61", "x", "Experience", 0, 60, errors()) == null);
        check("experience decimal", Validator.requireWholeNumber("2.5", "x", "Experience", 0, 60, errors()) == null);
        // dropdown placeholder
        check("placeholder rejected", Validator.requireChoice(0, "lab", "a laboratory", errors()) == 0);
        check("real choice", Validator.requireChoice(3, "lab", "a laboratory", errors()) == 3);
        // lookup names (dynamic dropdowns)
        check("lookup title case", "Sports Medicine".equals(Validator.requireLookupName("  sports   MEDICINE ", "s", "Specialty", errors())));
        check("lookup with &", "Ear Nose & Throat".equals(Validator.requireLookupName("ear nose & throat", "s", "Specialty", errors())));
        check("lookup digits rejected", Validator.requireLookupName("Ward 7", "s", "Specialty", errors()) == null);
        // dates
        check("dob future rejected", Validator.requireDateOfBirth(LocalDate.now().plusDays(1), "d", errors()) == null);
        check("dob 130 years rejected", Validator.requireDateOfBirth(LocalDate.now().minusYears(130), "d", errors()) == null);
        check("dob ok", Validator.requireDateOfBirth(LocalDate.of(2000, 5, 1), "d", errors()) != null);
        check("schedule date past rejected", Validator.requireTodayOrFuture(LocalDate.now().minusDays(1), "d", "Date", errors()) == null);
        check("schedule date today ok", Validator.requireTodayOrFuture(LocalDate.now(), "d", "Date", errors()) != null);
        check("report date future rejected", Validator.requireTodayOrPast(LocalDate.now().plusDays(1), "d", "Date", errors()) == null);
        // times
        check("end before start", !Validator.requireTimeRange(LocalTime.of(11, 0), LocalTime.of(9, 0), "s", "e", errors()));
        check("time range ok", Validator.requireTimeRange(LocalTime.of(9, 0), LocalTime.of(11, 0), "s", "e", errors()));
        check("clinic schedule before 08:00 rejected", !ScheduleController.isWithinClinicHours(LocalTime.of(7, 45), LocalTime.of(8, 30)));
        check("clinic schedule can start at 08:00", ScheduleController.isWithinClinicHours(LocalTime.of(8, 0), LocalTime.of(8, 15)));
        check("clinic schedule can end at 20:00", ScheduleController.isWithinClinicHours(LocalTime.of(19, 45), LocalTime.of(20, 0)));
        check("clinic schedule after 20:00 rejected", !ScheduleController.isWithinClinicHours(LocalTime.of(19, 45), LocalTime.of(20, 15)));
        check("clinic start at 20:00 rejected", !ScheduleController.isWithinClinicHours(LocalTime.of(20, 0), LocalTime.of(20, 0)));
        // Lab booking BVA: opening is included, closing is excluded.
        check("lab booking 07:59 rejected", !SearchLabTestController.isLabBookingTimeAllowed(LocalTime.of(7, 59)));
        check("lab booking 08:00 accepted", SearchLabTestController.isLabBookingTimeAllowed(LocalTime.of(8, 0)));
        check("lab booking 19:59 accepted", SearchLabTestController.isLabBookingTimeAllowed(LocalTime.of(19, 59)));
        check("lab booking 20:00 rejected", !SearchLabTestController.isLabBookingTimeAllowed(LocalTime.of(20, 0)));
        check("lab booking missing time rejected", !SearchLabTestController.isLabBookingTimeAllowed(null));
        // text lengths
        check("text too long rejected", Validator.requireText("x".repeat(201), "q", "Q", 2, 200, errors()) == null);
        check("optional text ok", "".equals(Validator.optionalText("   ", "q", "Q", 10, errors())));
        check("search bad chars", Validator.optionalSearch("<script>", "s", "Search", 50, errors()) == null);
        // slot splitting (Define Schedule)
        List<LocalTime[]> slots = ScheduleController.splitIntoSlots(LocalTime.of(9, 0), LocalTime.of(11, 0), 30);
        check("09:00-11:00 / 30 min = 4 slots", slots.size() == 4);
        check("first slot 09:00-09:30", slots.get(0)[0].equals(LocalTime.of(9, 0)) && slots.get(0)[1].equals(LocalTime.of(9, 30)));
        check("last slot 10:30-11:00", slots.get(3)[0].equals(LocalTime.of(10, 30)) && slots.get(3)[1].equals(LocalTime.of(11, 0)));
        check("uneven window rejected", ScheduleController.splitIntoSlots(LocalTime.of(9, 0), LocalTime.of(10, 15), 30).isEmpty());
        check("window shorter than slot", ScheduleController.splitIntoSlots(LocalTime.of(9, 0), LocalTime.of(9, 15), 30).isEmpty());
        check("end before start no slots", ScheduleController.splitIntoSlots(LocalTime.of(11, 0), LocalTime.of(9, 0), 30).isEmpty());
        // upload file signatures
        byte[] pdf = { 0x25, 0x50, 0x44, 0x46, 0x2D };
        byte[] png = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D };
        byte[] jpg = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 };
        check("pdf signature", "application/pdf".equals(UploadLabResultController.detectType("r.pdf", pdf)));
        check("png signature", "image/png".equals(UploadLabResultController.detectType("r.PNG", png)));
        check("jpg signature", "image/jpeg".equals(UploadLabResultController.detectType("r.jpeg", jpg)));
        check("renamed exe rejected", UploadLabResultController.detectType("r.pdf", new byte[] { 0x4D, 0x5A, 0, 0 }) == null);
        check("wrong extension rejected", UploadLabResultController.detectType("r.txt", pdf) == null);
        // migration file splitting
        List<String> statements = pulse.common.db.MigrationRunner.splitStatements("-- comment\nCREATE TABLE a (x INT);\nUPDATE a SET x = 1;\n");
        check("migration split into 2 statements", statements.size() == 2);

        System.out.println(passed + " checks passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }

    private static Map<String, String> errors() { return new HashMap<>(); }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else { failed++; System.out.println("FAILED: " + name); }
    }
}
