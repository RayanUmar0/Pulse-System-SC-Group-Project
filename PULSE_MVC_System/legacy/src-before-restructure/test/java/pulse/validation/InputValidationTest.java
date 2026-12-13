package pulse.validation;

import java.time.LocalDate;
import java.time.LocalTime;

/** Small dependency-free checks for the validation rules used by every controller. */
public final class InputValidationTest {
    private int passed;
    private InputValidationTest() { }

    public static void main(String[] args) throws Exception {
        InputValidationTest test = new InputValidationTest();
        test.validInputs();
        test.invalidInputs();
        System.out.println("Validation checks passed: " + test.passed);
    }

    private void validInputs() throws Exception {
        equal("Mujeeb Arshad", InputValidation.name(" Mujeeb Arshad ", "name"));
        equal("person@example.com", InputValidation.email("Person@example.com"));
        equal("Pulse123", InputValidation.password("Pulse123".toCharArray(), "password"));
        equal("03001234567", InputValidation.phone("03001234567", "contact"));
        equal(70, InputValidation.experience("70"));
        equal("1500.00", InputValidation.money("1500", "fee", true).toPlainString());
        equal(23L, InputValidation.id("23", "record"));
        equal(LocalTime.of(23,59), InputValidation.time("23:59", "time"));
        equal("optional", InputValidation.optionalText("optional", "notes", 20));
        equal("valid", InputValidation.requiredText("valid", "notes", 2, 10));
        equal(LocalDate.now().plusDays(1), InputValidation.futureDate(LocalDate.now().plusDays(1).toString(), "date"));
        equal("ONLINE", InputValidation.choice("online", "type", "ONLINE", "PHYSICAL"));
    }

    private void invalidInputs() throws Exception {
        rejects("name", () -> InputValidation.name("A", "name"));
        rejects("email", () -> InputValidation.email("not-an-email"));
        rejects("contact", () -> InputValidation.phone("12345", "contact"));
        rejects("password", () -> InputValidation.password("lettersOnly".toCharArray(), "password"));
        rejects("password", () -> InputValidation.password("Pulse 123".toCharArray(), "password"));
        rejects("experience", () -> InputValidation.experience("71"));
        rejects("fee", () -> InputValidation.money("-5", "fee", true));
        rejects("fee", () -> InputValidation.money("1.234", "fee", true));
        rejects("record", () -> InputValidation.id("0", "record"));
        rejects("date", () -> InputValidation.futureDate(LocalDate.now().toString(), "date"));
        rejects("time", () -> InputValidation.time("25:10", "time"));
        rejects("notes", () -> InputValidation.requiredText("", "notes", 2, 10));
        rejects("type", () -> InputValidation.choice("unknown", "type", "ONLINE", "PHYSICAL"));
        rejects("search", () -> InputValidation.searchText("<script>", "search", 80));
    }

    private void rejects(String field, Checked operation) throws Exception {
        try { operation.run(); throw new AssertionError("Expected validation failure for " + field); }
        catch (ValidationException exception) {
            if (!field.equals(exception.field())) throw new AssertionError("Expected field " + field + ", got " + exception.field());
            passed++;
        }
    }

    private void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
        passed++;
    }

    @FunctionalInterface private interface Checked { void run() throws Exception; }
}
