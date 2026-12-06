package org.example.db;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Where the database connection settings come from.
 *
 * Nothing is hard-coded in the Java source. The values are read in this
 * order, and the later source wins:
 *
 *   1. built-in defaults (localhost:5432/payroll_db, user postgres)
 *   2. src/main/resources/db.properties
 *   3. the environment variables PAYCORE_DB_URL, PAYCORE_DB_USER and
 *      PAYCORE_DB_PASSWORD
 *
 * The defaults only exist so a standard local PostgreSQL install works
 * without editing anything. Change db.properties to match your server.
 */
public final class DatabaseConfig {

    public static final String ENV_URL = "PAYCORE_DB_URL";
    public static final String ENV_USER = "PAYCORE_DB_USER";
    public static final String ENV_PASSWORD = "PAYCORE_DB_PASSWORD";

    private static final String RESOURCE = "/db.properties";
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/payroll_db";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASSWORD = "postgres";

    private final String url;
    private final String user;
    private final String password;
    private final String source;

    private DatabaseConfig(String url, String user, String password, String source) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.source = source;
    }

    /** Reads db.properties and the environment variables. */
    public static DatabaseConfig load() {
        Properties properties = new Properties();
        String source = "built-in defaults";
        try (InputStream in = DatabaseConfig.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                properties.load(in);
                source = "src/main/resources/db.properties";
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + RESOURCE + ": " + e.getMessage(), e);
        }

        String url = firstSet(properties.getProperty("db.url"), DEFAULT_URL);
        String user = firstSet(properties.getProperty("db.user"), DEFAULT_USER);
        String password = firstSet(properties.getProperty("db.password"), DEFAULT_PASSWORD);

        if (isSet(System.getenv(ENV_URL)) || isSet(System.getenv(ENV_USER)) || isSet(System.getenv(ENV_PASSWORD))) {
            url = firstSet(System.getenv(ENV_URL), url);
            user = firstSet(System.getenv(ENV_USER), user);
            password = firstSet(System.getenv(ENV_PASSWORD), password);
            source = source + " plus environment variables";
        }
        return new DatabaseConfig(url, user, password, source);
    }

    /** Builds settings in code, mainly for tests. */
    public static DatabaseConfig of(String url, String user, String password) {
        return new DatabaseConfig(url, user, password, "code");
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    /**
     * A short summary for error dialogs. The password is never printed,
     * only its length, so the message can be shown or pasted safely.
     */
    public String describe() {
        return "  URL      : " + url + "\n"
                + "  User     : " + user + "\n"
                + "  Password : " + (password.isEmpty() ? "(empty)" : "(set, " + password.length() + " characters)") + "\n"
                + "  Read from: " + source;
    }

    @Override
    public String toString() {
        return "DatabaseConfig[" + url + ", user=" + user + "]";
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }

    private static String firstSet(String value, String fallback) {
        return isSet(value) ? value.trim() : fallback;
    }
}
