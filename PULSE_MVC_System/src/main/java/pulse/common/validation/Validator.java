package pulse.common.validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * ALL input rules of PULSE live here. Every Controller calls these methods before saving.
 *
 * How a rule works (same pattern for every method):
 *   1. take the raw value from the View
 *   2. trim / clean it
 *   3. if it breaks the rule, put  field -> message  into the errors map and return null
 *   4. otherwise return the clean value
 * The Controller checks  errors.isEmpty()  at the end and only then calls the Repository.
 * The rules are listed field by field in docs/VALIDATION_RULES.md.
 */
public final class Validator {
    public static final String NAME_PATTERN = "[\\p{L}][\\p{L} .'-]*";
    public static final String EMAIL_PATTERN =
            "(?i)[a-z0-9._%+-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+";
    public static final String PHONE_PATTERN = "03[0-9]{9}";
    public static final String LOOKUP_PATTERN = "[\\p{L}][\\p{L} &/-]*";
    public static final String SEARCH_PATTERN = "[\\p{L}\\p{N} .,'()&/+-]*";
    public static final BigDecimal MONEY_MAX = new BigDecimal("1000000.00");

    private Validator() { }

    /** Trims a value; null becomes "". */
    public static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s{2,}", " ");
    }

    /** Required free text with a length range, e.g. qualifications 2..200. */
    public static String requireText(String value, String field, String label, int min, int max,
                                     Map<String, String> errors) {
        String text = clean(value);
        if (text.isEmpty()) return error(errors, field, label + " is required.");
        if (text.length() < min) return error(errors, field, label + " must be at least " + min + " characters.");
        if (text.length() > max) return error(errors, field, label + " must be at most " + max + " characters.");
        return text;
    }

    /** Optional free text: may be empty, but never longer than max (we reject, never cut). */
    public static String optionalText(String value, String field, String label, int max, Map<String, String> errors) {
        String text = clean(value);
        if (text.length() > max) return error(errors, field, label + " must be at most " + max + " characters.");
        return text;
    }

    /** Person name: letters, spaces, . ' -  and 2 to 100 characters. */
    public static String requireName(String value, String field, String label, Map<String, String> errors) {
        String text = requireText(value, field, label, 2, 100, errors);
        if (text == null) return null;
        if (!text.matches(NAME_PATTERN)) {
            return error(errors, field, label + " can contain letters, spaces, dot, apostrophe and hyphen only.");
        }
        return text;
    }

    /** Email: valid format, at most 150 characters, stored in lower case. Uniqueness is checked by the Controller. */
    public static String requireEmail(String value, String field, Map<String, String> errors) {
        String text = clean(value).toLowerCase(Locale.ROOT);
        if (text.isEmpty()) return error(errors, field, "Email is required.");
        if (text.length() > 150) return error(errors, field, "Email must be at most 150 characters.");
        if (!text.matches(EMAIL_PATTERN)) return error(errors, field, "Enter a valid email, e.g. ali@example.com.");
        return text;
    }

    /** Password: 8 to 64 characters, no spaces, at least one letter and one digit, confirmation must match. */
    public static boolean requirePassword(char[] password, char[] confirm, String field, String confirmField,
                                          Map<String, String> errors) {
        String problem = passwordProblem(password);
        if (problem != null) {
            errors.put(field, problem);
            return false;
        }
        if (confirm == null || !Arrays.equals(password, confirm)) {
            errors.put(confirmField, "Passwords do not match.");
            return false;
        }
        return true;
    }

    /** Returns what is wrong with a password, or null when it is fine. Used by requirePassword and the tests. */
    public static String passwordProblem(char[] password) {
        if (password == null || password.length == 0) return "Password is required.";
        if (password.length < 8 || password.length > 64) return "Password must be 8 to 64 characters.";
        boolean letter = false;
        boolean digit = false;
        for (char ch : password) {
            if (Character.isWhitespace(ch)) return "Password cannot contain spaces.";
            if (Character.isLetter(ch)) letter = true;
            if (Character.isDigit(ch)) digit = true;
        }
        if (!letter || !digit) return "Password needs at least one letter and one number.";
        return null;
    }

    /** Pakistani mobile number: 03XXXXXXXXX or 03XX-XXXXXXX. Returns the 11 digits without the dash. */
    public static String requirePhone(String value, String field, Map<String, String> errors) {
        String text = clean(value).replace("-", "").replace(" ", "");
        if (text.isEmpty()) return error(errors, field, "Contact number is required.");
        if (!text.matches(PHONE_PATTERN)) return error(errors, field, "Enter a mobile number like 0300-1234567.");
        return text;
    }

    /** Money (fee, price, amount): a number greater than 0, max 2 decimals, at most Rs. 1,000,000. */
    public static BigDecimal requireMoney(String value, String field, String label, Map<String, String> errors) {
        String text = clean(value).replace(",", "");
        if (text.isEmpty()) { error(errors, field, label + " is required."); return null; }
        try {
            BigDecimal amount = new BigDecimal(text);
            if (amount.signum() <= 0) { error(errors, field, label + " must be greater than 0."); return null; }
            if (amount.scale() > 2) { error(errors, field, label + " can have at most 2 decimal places."); return null; }
            if (amount.compareTo(MONEY_MAX) > 0) { error(errors, field, label + " cannot be more than Rs. 1,000,000."); return null; }
            return amount.setScale(2);
        } catch (NumberFormatException exception) {
            error(errors, field, label + " must be a number, e.g. 1500.00.");
            return null;
        }
    }

    /** Whole number inside a range, e.g. experience 0..60. */
    public static Integer requireWholeNumber(String value, String field, String label, int min, int max,
                                             Map<String, String> errors) {
        String text = clean(value);
        if (text.isEmpty()) { error(errors, field, label + " is required."); return null; }
        try {
            int number = Integer.parseInt(text);
            if (number < min || number > max) {
                error(errors, field, label + " must be between " + min + " and " + max + ".");
                return null;
            }
            return number;
        } catch (NumberFormatException exception) {
            error(errors, field, label + " must be a whole number.");
            return null;
        }
    }

    /** A dropdown choice: the id must be a real row (> 0), never the "Select ..." placeholder (id 0). */
    public static long requireChoice(long id, String field, String label, Map<String, String> errors) {
        if (id <= 0) {
            errors.put(field, "Please select " + label + ".");
            return 0;
        }
        return id;
    }

    /**
     * A value typed into a dynamic dropdown (specialty, city, test category).
     * Trims, collapses spaces, converts to Title Case, and allows letters, spaces, & - /  (2 to 60 chars).
     */
    public static String requireLookupName(String value, String field, String label, Map<String, String> errors) {
        return requireLookupName(value, field, label, 60, errors);
    }

    /** Same rule with a different longest length (payment method names fit in 20 characters). */
    public static String requireLookupName(String value, String field, String label, int max, Map<String, String> errors) {
        String text = toTitleCase(clean(value));
        if (text.isEmpty()) return error(errors, field, label + " is required. Pick one or type a new one.");
        if (text.length() < 2 || text.length() > max) return error(errors, field, label + " must be 2 to " + max + " characters.");
        if (!text.matches(LOOKUP_PATTERN)) {
            return error(errors, field, label + " can contain letters, spaces, &, - and / only.");
        }
        return text;
    }

    /** "sports   medicine" -> "Sports Medicine". */
    public static String toTitleCase(String value) {
        String text = clean(value).toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();
        boolean startOfWord = true;
        for (char ch : text.toCharArray()) {
            out.append(startOfWord ? Character.toUpperCase(ch) : ch);
            startOfWord = ch == ' ' || ch == '-' || ch == '/' || ch == '&';
        }
        return out.toString();
    }

    /** Optional search box text: letters, numbers and common punctuation, at most max characters. */
    public static String optionalSearch(String value, String field, String label, int max, Map<String, String> errors) {
        String text = clean(value);
        if (text.length() > max) return error(errors, field, label + " must be at most " + max + " characters.");
        if (!text.matches(SEARCH_PATTERN)) return error(errors, field, label + " can contain letters, numbers and spaces only.");
        return text;
    }

    /** Date of birth: required, in the past, age 0 to 120 years. */
    public static LocalDate requireDateOfBirth(LocalDate date, String field, Map<String, String> errors) {
        if (date == null) { errors.put(field, "Date of birth is required."); return null; }
        if (!date.isBefore(LocalDate.now())) { errors.put(field, "Date of birth must be in the past."); return null; }
        if (Period.between(date, LocalDate.now()).getYears() > 120) {
            errors.put(field, "Date of birth cannot be more than 120 years ago.");
            return null;
        }
        return date;
    }

    /** A schedule / appointment / report date that must be today or later (and within one year). */
    public static LocalDate requireTodayOrFuture(LocalDate date, String field, String label, Map<String, String> errors) {
        if (date == null) { errors.put(field, label + " is required."); return null; }
        if (date.isBefore(LocalDate.now())) { errors.put(field, label + " cannot be in the past."); return null; }
        if (date.isAfter(LocalDate.now().plusYears(1))) { errors.put(field, label + " must be within one year."); return null; }
        return date;
    }

    /** A report date that must be today or earlier. */
    public static LocalDate requireTodayOrPast(LocalDate date, String field, String label, Map<String, String> errors) {
        if (date == null) { errors.put(field, label + " is required."); return null; }
        if (date.isAfter(LocalDate.now())) { errors.put(field, label + " cannot be in the future."); return null; }
        return date;
    }

    /** Start and end time: both chosen, end after start. */
    public static boolean requireTimeRange(LocalTime start, LocalTime end, String startField, String endField,
                                           Map<String, String> errors) {
        if (start == null) { errors.put(startField, "Start time is required."); return false; }
        if (end == null) { errors.put(endField, "End time is required."); return false; }
        if (!end.isAfter(start)) { errors.put(endField, "End time must be after the start time."); return false; }
        return true;
    }

    private static <T> T error(Map<String, String> errors, String field, String message) {
        errors.putIfAbsent(field, message);
        return null;
    }
}
