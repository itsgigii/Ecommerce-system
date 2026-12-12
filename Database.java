import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Plain JDBC connection factory (DriverManager). Settings are read from db.properties in the
// working directory; the environment variables DB_URL, DB_USER and DB_PASSWORD override the file.
public final class Database {

    private static final String CONFIG_FILE = "db.properties";
    private static Properties settings;

    private Database() {
    }

    // Callers open the connection in try-with-resources so it is always closed
    public static Connection getConnection() {
        Properties p = settings();
        String url = p.getProperty("db.url");
        try {
            return DriverManager.getConnection(url, p.getProperty("db.user"), p.getProperty("db.password"));
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to " + url + " (" + e.getMessage() + ")", e);
        }
    }

    // Money is kept as double in the domain classes, but stored as exact DECIMAL(12,2) in MySQL
    public static BigDecimal toDecimal(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static synchronized Properties settings() {
        if (settings != null) {
            return settings;
        }
        Properties p = new Properties();
        Path file = Path.of(CONFIG_FILE);
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException e) {
                throw new DataAccessException("Could not read " + CONFIG_FILE, e);
            }
        }
        override(p, "db.url", "DB_URL");
        override(p, "db.user", "DB_USER");
        override(p, "db.password", "DB_PASSWORD");
        if (p.getProperty("db.url") == null || p.getProperty("db.user") == null) {
            throw new DataAccessException("No database settings found. Copy db.properties.example to "
                    + CONFIG_FILE + " in the project folder and fill in your MySQL user and password.");
        }
        settings = p;
        return p;
    }

    private static void override(Properties p, String key, String envName) {
        String value = System.getenv(envName);
        if (value != null && !value.isBlank()) {
            p.setProperty(key, value);
        }
    }
}
