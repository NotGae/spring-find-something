package com.notgae.findsomething.s3.exceptions;

public class PresignedUrlGenerationException extends RuntimeException {
    public PresignedUrlGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
