package pulse.validation;

/** A user-correctable input error identified by its form field. */
public final class ValidationException extends Exception {
    private final String field;

    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() { return field; }
}
