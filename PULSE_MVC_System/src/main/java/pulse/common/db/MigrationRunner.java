package pulse.common.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Applies the numbered files in database/migrations to the EXISTING database, each file once.
 * It never drops or truncates anything. Applied files are recorded in the schema_migration table.
 * Run by ./migrate.sh and also once when the app starts.
 */
public final class MigrationRunner {
    private MigrationRunner() { }

    public static void main(String[] args) throws Exception {
        List<String> applied = applyPending();
        System.out.println(applied.isEmpty() ? "Database is up to date. No migration was needed."
                : "Applied migrations: " + applied);
    }

    /** Runs every migration file that is not yet listed in schema_migration and returns their names. */
    public static List<String> applyPending() throws SQLException, IOException {
        Path folder = Path.of("database", "migrations");
        List<String> appliedNow = new ArrayList<>();
        if (!Files.isDirectory(folder)) return appliedNow;
        List<Path> files;
        try (Stream<Path> list = Files.list(folder)) {
            files = list.filter(p -> p.getFileName().toString().endsWith(".sql")).sorted().toList();
        }
        try (Connection connection = DatabaseConnection.open();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS schema_migration ("
                    + "version VARCHAR(80) NOT NULL PRIMARY KEY, "
                    + "applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB");
            for (Path file : files) {
                String version = file.getFileName().toString();
                if (isApplied(connection, version)) continue;
                for (String sql : splitStatements(Files.readString(file, StandardCharsets.UTF_8))) {
                    statement.execute(sql);
                }
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO schema_migration (version) VALUES (?)")) {
                    insert.setString(1, version);
                    insert.executeUpdate();
                }
                appliedNow.add(version);
            }
        }
        return appliedNow;
    }

    private static boolean isApplied(Connection connection, String version) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT COUNT(*) FROM schema_migration WHERE version = ?")) {
            query.setString(1, version);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getInt(1) > 0;
            }
        }
    }

    /** Removes "--" comment lines and splits the file on ";" at the end of a line. */
    public static List<String> splitStatements(String script) {
        StringBuilder clean = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) clean.append(line).append('\n');
        }
        List<String> statements = new ArrayList<>();
        for (String part : clean.toString().split(";\\s*\\n")) {
            String sql = part.trim();
            if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1);
            if (!sql.isBlank()) statements.add(sql);
        }
        return statements;
    }
}
