package org.example.db;

/**
 * Thrown when the payroll database cannot be reached, or when the tables
 * are missing. The message is written for a person to read: it says what
 * failed, which server was tried, and what to check next.
 */
public class DatabaseUnavailableException extends RuntimeException {

    public DatabaseUnavailableException(String message) {
        super(message);
    }

    public DatabaseUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
