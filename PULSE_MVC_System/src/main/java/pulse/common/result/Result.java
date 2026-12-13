package pulse.common.result;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What every Controller method returns to its View.
 *   success      true or false
 *   data         the value the View needs (a list, a saved id, ...), may be null
 *   message      one line for the status bar
 *   fieldErrors  field key -> error text, shown in red directly under that field
 * Views never see exceptions; they only read a Result.
 */
public final class Result<T> {
    private final boolean success;
    private final T data;
    private final String message;
    private final Map<String, String> fieldErrors;

    private Result(boolean success, T data, String message, Map<String, String> fieldErrors) {
        this.success = success;
        this.data = data;
        this.message = message;
        this.fieldErrors = fieldErrors;
    }

    /** Successful action with data and a message for the status bar. */
    public static <T> Result<T> ok(T data, String message) {
        return new Result<>(true, data, message, new LinkedHashMap<>());
    }

    /** Failed action with one general message (no particular field). */
    public static <T> Result<T> fail(String message) {
        return new Result<>(false, null, message, new LinkedHashMap<>());
    }

    /** Failed validation: one message per field. */
    public static <T> Result<T> invalid(Map<String, String> fieldErrors) {
        return new Result<>(false, null, "Please correct the highlighted fields.", fieldErrors);
    }

    public boolean isSuccess() { return success; }
    public T getData() { return data; }
    public String getMessage() { return message; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
}
