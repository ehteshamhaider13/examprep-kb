package com.examprep.exception;

/**
 * Thrown when an invalid state transition is attempted on a Resource entity.
 */
public class InvalidResourceStateException extends Exception {
    public InvalidResourceStateException(String message) {
        super(message);
    }
}