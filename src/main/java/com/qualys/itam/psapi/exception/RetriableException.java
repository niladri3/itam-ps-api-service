package com.qualys.itam.psapi.exception;

public class RetriableException extends RuntimeException {

    public RetriableException(String message) {
        super(message);
    }

    public RetriableException(String message, Throwable cause) {
        super(message, cause);
    }
}