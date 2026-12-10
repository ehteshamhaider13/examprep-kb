package com.examprep.exception;

/**
 * Thrown when uploaded resource metadata, file size, or input parameters fail validation.
 */
public class ResourceValidationException extends Exception {
    public ResourceValidationException(String message) {
        super(message);
    }
}