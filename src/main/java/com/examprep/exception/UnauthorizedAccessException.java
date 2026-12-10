package com.examprep.exception;

/**
 * Thrown when a user lacks permission or valid authentication to perform an action.
 */
public class UnauthorizedAccessException extends Exception {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}