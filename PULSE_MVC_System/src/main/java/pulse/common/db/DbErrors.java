package pulse.common.db;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Shared helper used by every Controller.
 * Turns a technical SQLException into a plain message for the screen, and writes the technical
 * details (never passwords or health data, only the exception) to logs/pulse.log.
 */
public final class DbErrors {
    private DbErrors() { }

    /** Returns a friendly message. The screen never shows SQL, stack traces or vendor errors. */
    public static String friendly(SQLException exception) {
        log(exception);
        int code = exception.getErrorCode();
        if (code == 1062) return "This record already exists. Please use a different value.";
        if (code == 1451) return "This record is used by other records, so it cannot be removed. Deactivate it instead.";
        if (code == 1452) return "A selected item no longer exists. Refresh the screen and try again.";
        if (code == 3819) return "A value is outside the allowed range. Please check the form.";
        if (code == 1406) return "One of the values is too long. Please shorten it.";
        if (code == 0 || code == 1045 || code == 1049 || "08S01".equals(exception.getSQLState())) {
            return "Cannot reach the database. Check that MySQL is running and config/db.properties is correct.";
        }
        return "The action could not be saved. Please try again.";
    }

    /** Writes an error to logs/pulse.log with a time stamp. */
    public static void log(Exception exception) {
        try {
            Path folder = Path.of("logs");
            Files.createDirectories(folder);
            StringWriter text = new StringWriter();
            exception.printStackTrace(new PrintWriter(text));
            String entry = LocalDateTime.now() + "  " + text + System.lineSeparator();
            Files.writeString(folder.resolve("pulse.log"), entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // logging must never break the screen
        }
    }
}
