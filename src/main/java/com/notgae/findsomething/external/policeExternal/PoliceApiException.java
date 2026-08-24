package com.notgae.findsomething.external.policeExternal;

public class PoliceApiException extends RuntimeException {

    public PoliceApiException(String message) {
        super(message);
    }

    public PoliceApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
