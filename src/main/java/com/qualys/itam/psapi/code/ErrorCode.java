package com.qualys.itam.psapi.code;

public abstract class ErrorCode {

    private String errorCode;
    private String message;

    protected ErrorCode(String errorCode, String message) {
        this.errorCode = errorCode;
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public String getErrorCode() {
        return errorCode;
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
}