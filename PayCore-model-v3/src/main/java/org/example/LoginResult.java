package org.example;

public class LoginResult {
    public enum Status {
        SUCCESS,
        USER_NOT_FOUND,
        INVALID_PASSWORD,
        ACCOUNT_INACTIVE,
        INVALID_INPUT
    }

    private final Status status;
    private final String message;
    private final Employee employee;

    public LoginResult(Status status, String message, Employee employee) {
        this.status = status;
        this.message = message;
        this.employee = employee;
    }

    public boolean isSuccess() {
        return this.status == Status.SUCCESS;
    }

    public Status getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Employee getEmployee() {
        return employee;
    }
}