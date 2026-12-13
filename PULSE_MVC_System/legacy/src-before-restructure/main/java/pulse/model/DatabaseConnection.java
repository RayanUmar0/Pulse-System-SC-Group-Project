package pulse.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Opens one JDBC connection using local configuration or environment variables. */
public final class DatabaseConnection {
    private DatabaseConnection() { }

    public static Connection open() throws SQLException {
        Properties properties = new Properties();
        Path configPath = Path.of(System.getProperty("pulse.config", "config/db.properties"));
        if (Files.isRegularFile(configPath)) {
            try (InputStream input = Files.newInputStream(configPath)) {
                properties.load(input);
            } catch (IOException exception) {
                throw new SQLException("Could not read config/db.properties.", exception);
            }
        }

        String url = setting("PULSE_DB_URL", properties, "db.url",
                "jdbc:mysql://localhost:3306/pulse_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = setting("PULSE_DB_USER", properties, "db.user", "");
        String password = setting("PULSE_DB_PASSWORD", properties, "db.password", "");
        if (user.isBlank()) throw new SQLException("MySQL username is not configured. Copy config/db.properties.example to config/db.properties and enter your local credentials.");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("MySQL Connector/J is missing from lib/.", exception);
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException exception) {
            throw new SQLException("Database connection failed. Check MySQL and config/db.properties.", exception);
        }
    }

    private static String setting(String environment, Properties properties, String key, String fallback) {
        String value = System.getenv(environment);
        if (value != null && !value.isBlank()) return value;
        value = properties.getProperty(key);
        return value == null ? fallback : value.trim();
    }
}
