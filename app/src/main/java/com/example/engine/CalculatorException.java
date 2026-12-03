package com.example.engine;

/**
 * Custom exception representing calculation errors such as division by zero,
 * mathematical domain errors, and malformed expressions.
 */
public class CalculatorException extends Exception {

    public enum ErrorType {
        DIVIDE_BY_ZERO,
        DOMAIN_ERROR,
        SYNTAX_ERROR
    }

    private final ErrorType errorType;

    public CalculatorException(ErrorType errorType, String message) {
        super(message);
        this.errorType = errorType;
    }

    public ErrorType getErrorType() {
        return errorType;
    }
}
