package org.example.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * The one place that opens a JDBC connection.
 * Every failure is turned into a DatabaseUnavailableException with a
 * readable message, so the application never dies with a raw SQLException
 * on the console.
 */
public final class DatabaseConnection {

    /** How long to wait for the server before giving up, in seconds. */
    private static final int LOGIN_TIMEOUT_SECONDS = 5;

    private static final String DRIVER_CLASS = "org.postgresql.Driver";
    private static final String DRIVER_VERSION = "42.7.15";

    private DatabaseConnection() {
    }

    /** Opens a connection using db.properties / environment variables. */
    public static Connection open() {
        return open(DatabaseConfig.load());
    }

    /** Opens a connection using the given settings. */
    public static Connection open(DatabaseConfig config) {
        DatabaseConfig settings = (config == null) ? DatabaseConfig.load() : config;
        loadDriver();
        DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
        try {
            return DriverManager.getConnection(settings.getUrl(), settings.getUser(), settings.getPassword());
        } catch (SQLException e) {
            throw new DatabaseUnavailableException(explain(settings, e), e);
        }
    }

    private static void loadDriver() {
        try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            throw new DatabaseUnavailableException(
                    "The PostgreSQL JDBC driver is not on the classpath.\n\n"
                            + "Add this dependency to pom.xml and run mvn clean package again:\n\n"
                            + "  <dependency>\n"
                            + "    <groupId>org.postgresql</groupId>\n"
                            + "    <artifactId>postgresql</artifactId>\n"
                            + "    <version>" + DRIVER_VERSION + "</version>\n"
                            + "  </dependency>", e);
        }
    }

    private static String explain(DatabaseConfig settings, SQLException e) {
        String reason = (e.getMessage() == null || e.getMessage().isBlank())
                ? e.getClass().getSimpleName()
                : e.getMessage();
        return "PayCore could not connect to the payroll database.\n\n"
                + settings.describe() + "\n\n"
                + "Reason: " + reason + "\n\n"
                + "Check that:\n"
                + "  1. PostgreSQL is installed and the server is running.\n"
                + "  2. The database exists:      createdb -U postgres payroll_db\n"
                + "  3. The tables exist:         psql -U postgres -d payroll_db -f db/schema.sql\n"
                + "  4. The URL, user and password in src/main/resources/db.properties match your server.\n"
                + "     You can also set " + DatabaseConfig.ENV_URL + ", " + DatabaseConfig.ENV_USER
                + " and " + DatabaseConfig.ENV_PASSWORD + ".";
    }
}
