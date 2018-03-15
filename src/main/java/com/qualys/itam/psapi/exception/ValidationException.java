package com.qualys.itam.psapi.exception;

import com.qualys.itam.psapi.code.ErrorCode;


public class ValidationException extends Exception {

    private ErrorCode errorCode;
    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
