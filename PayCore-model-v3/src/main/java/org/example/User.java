package org.example;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public abstract class User {
    private String username;
    private String password;
    private String role;
    private boolean isActive;

    // Constructor
    public User(String username, String plainPassword, String role, boolean isActive) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role cannot be empty");
        }
        validatePassword(plainPassword);

        this.username = username.trim();
        this.password = hashPassword(plainPassword);
        this.role = role.trim();
        this.isActive = isActive;
    }

    // Verify password only
    public boolean verifyPassword(String plainPassword) {
        if (plainPassword == null) {
            return false;
        }
        String hashedInput = hashPassword(plainPassword);
        return this.password.equals(hashedInput);
    }

    // Authenticate
    public boolean authenticate(String user, String plainPassword) {
        if (user == null || plainPassword == null) {
            return false;
        }
        return this.username.equalsIgnoreCase(user.trim())
                && verifyPassword(plainPassword)
                && this.isActive;
    }

    public void changePassword(String newPlainPassword) {
        validatePassword(newPlainPassword);
        this.password = hashPassword(newPlainPassword);
    }

    // --- Persistence Helpers (Already-Hashed Password) ---

    public String getPasswordHash() {
        return this.password;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash cannot be empty");
        }
        this.password = passwordHash.trim();
    }

    // --- Password Validation & Strength Meter ---

    public static void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long");
        }
        boolean hasUpper = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }

        if (!hasUpper) {
            throw new IllegalArgumentException("Password must contain at least one uppercase letter");
        }
        if (!hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one number");
        }
        if (!hasSpecial) {
            throw new IllegalArgumentException("Password must contain at least one special character");
        }
    }

    public static String evaluatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            return "Weak";
        }

        int score = 0;
        if (password.length() >= 8) score++;
        if (password.length() >= 12) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[a-z].*")) score++;
        if (password.matches(".*[0-9].*")) score++;
        if (password.matches(".*[^a-zA-Z0-9\\s].*")) score++;

        if (score <= 3) {
            return "Weak";
        } else if (score <= 5) {
            return "Medium";
        } else {
            return "Strong";
        }
    }

    // --- Hashing ---

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(password.getBytes());

            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("hashing out of function range", e);
        }
    }

    // Getters and Setters
    public String getRole() { return this.role; }
    public String getUsername() { return username; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { this.isActive = active; }
}