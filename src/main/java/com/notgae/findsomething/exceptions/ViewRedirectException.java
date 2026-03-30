package com.notgae.findsomething.exceptions;

public class ViewRedirectException extends RuntimeException{
    private final String redirectUrl;

    public ViewRedirectException(String message, String redirectUrl) {
        super(message);
        this.redirectUrl = redirectUrl;
    }

    public String getRedirectUrl() {
        return redirectUrl;
    }
}
