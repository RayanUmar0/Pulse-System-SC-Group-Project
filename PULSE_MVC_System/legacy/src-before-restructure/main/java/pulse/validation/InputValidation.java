package pulse.validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Central input rules used by controllers. Views also show hints, but never replace these checks. */
public final class InputValidation {
    private static final String NAME = "[\\p{L}][\\p{L} .'-]{1,49}";
    private static final String SEARCH_TEXT = "[\\p{L}\\p{N} .,'()&/+_-]*";
    private static final String PHONE = "03[0-9]{9}";
    private static final String EMAIL = "(?i)[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+";

    private InputValidation() { }

    public static String name(String value, String field) throws ValidationException {
        String clean = trim(value);
        if (!clean.matches(NAME)) fail(field, "Enter 2–50 letters; spaces, apostrophes, periods and hyphens are allowed.");
        return clean;
    }

    public static String email(String value) throws ValidationException {
        String clean = trim(value).toLowerCase(Locale.ROOT);
        if (clean.length() > 100 || !clean.matches(EMAIL)) fail("email", "Enter a valid email address (maximum 100 characters).");
        return clean;
    }

    public static String password(char[] value, String field) throws ValidationException {
        if (value == null || value.length < 8 || value.length > 64) fail(field, "Password must be 8–64 characters.");
        boolean letter = false, digit = false;
        for (char ch : value) {
            if (Character.isWhitespace(ch)) fail(field, "Password cannot contain spaces.");
            letter |= Character.isLetter(ch);
            digit |= Character.isDigit(ch);
        }
        if (!letter || !digit) fail(field, "Password must contain at least one letter and one number.");
        return new String(value);
    }

    public static String phone(String value, String field) throws ValidationException {
        String clean = trim(value);
        if (!clean.matches(PHONE)) fail(field, "Enter an 11-digit Pakistani mobile number starting with 03.");
        return clean;
    }

    public static String searchText(String value, String field, int max) throws ValidationException {
        String clean = trim(value);
        if (clean.length() > max || !clean.matches(SEARCH_TEXT)) {
            fail(field, "Use letters, numbers, spaces and common punctuation only (maximum " + max + " characters).");
        }
        return clean;
    }

    public static String requiredText(String value, String field, int min, int max) throws ValidationException {
        String clean = trim(value);
        if (clean.length() < min || clean.length() > max) {
            fail(field, "Enter between " + min + " and " + max + " characters.");
        }
        return clean;
    }

    public static String optionalText(String value, String field, int max) throws ValidationException {
        String clean = trim(value);
        if (clean.length() > max) fail(field, "Keep this field within " + max + " characters.");
        return clean;
    }

    public static int experience(String value) throws ValidationException {
        try {
            int years = Integer.parseInt(trim(value));
            if (years < 0 || years > 70) throw new NumberFormatException();
            return years;
        } catch (NumberFormatException exception) {
            fail("experience", "Enter whole years from 0 to 70.");
            return 0;
        }
    }

    public static BigDecimal money(String value, String field, boolean allowZero) throws ValidationException {
        try {
            BigDecimal amount = new BigDecimal(trim(value));
            if (amount.scale() > 2 || amount.precision() > 10 || amount.signum() < 0 || (!allowZero && amount.signum() == 0)) {
                throw new NumberFormatException();
            }
            return amount.setScale(2);
        } catch (NumberFormatException exception) {
            fail(field, allowZero ? "Enter a valid amount from Rs. 0 to Rs. 99,999,999.99." : "Enter a positive amount with at most two decimal places.");
            return BigDecimal.ZERO;
        }
    }

    public static LocalDate date(String value, String field) throws ValidationException {
        try { return LocalDate.parse(trim(value)); }
        catch (DateTimeParseException exception) { fail(field, "Enter a date in YYYY-MM-DD format."); return null; }
    }

    public static LocalDate futureDate(String value, String field) throws ValidationException {
        LocalDate date = date(value, field);
        if (!date.isAfter(LocalDate.now())) fail(field, "Choose a future date.");
        return date;
    }

    public static LocalDate pastOrTodayDate(String value, String field) throws ValidationException {
        LocalDate date = date(value, field);
        if (date.isAfter(LocalDate.now())) fail(field, "Date cannot be in the future.");
        return date;
    }

    public static LocalTime time(String value, String field) throws ValidationException {
        try { return LocalTime.parse(trim(value)); }
        catch (DateTimeParseException exception) { fail(field, "Enter a valid time in HH:MM format."); return null; }
    }

    public static long id(String value, String field) throws ValidationException {
        try {
            long id = Long.parseLong(trim(value));
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (NumberFormatException exception) {
            fail(field, "Select a valid record from the list.");
            return 0;
        }
    }

    public static String choice(String value, String field, String... allowed) throws ValidationException {
        String clean = trim(value);
        for (String option : allowed) if (option.equalsIgnoreCase(clean)) return option;
        fail(field, "Choose one of the listed options.");
        return "";
    }

    public static String trim(String value) { return value == null ? "" : value.trim(); }
    private static void fail(String field, String message) throws ValidationException { throw new ValidationException(field, message); }
}
