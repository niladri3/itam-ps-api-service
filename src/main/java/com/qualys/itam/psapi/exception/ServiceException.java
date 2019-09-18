package com.qualys.itam.psapi.exception;

import com.qualys.itam.psapi.code.ErrorCode;
import org.slf4j.helpers.MessageFormatter;

public class ServiceException extends RuntimeException {

    private ErrorCode errorCode;
    private Throwable cause;
    private Object[] messageParams;

    public ServiceException(String errorMsg, Throwable cause) {
        this.messageParams = new String[] {errorMsg};
        this.cause = cause;
    }

    public ServiceException(ErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public ServiceException(ErrorCode errorCode, Throwable cause) {
        this.errorCode = errorCode;
        this.cause = cause;
    }

    public ServiceException(ErrorCode errorCode, Object... messageParams) {
        this.errorCode = errorCode;
        this.messageParams = messageParams;
    }

    public ServiceException(ErrorCode errorCode, Throwable cause, Object... messageParams) {
        this.errorCode = errorCode;
        this.cause = cause;
        this.messageParams = messageParams;
    }

    public String getMessage() {
        if(messageParams != null) {
            return MessageFormatter.arrayFormat(errorCode.getMessage(), messageParams).getMessage();
        } else {
            return errorCode.getMessage();
        }
    }

    public String getErrorCode() {
        return errorCode.getErrorCode();
    }


    public void setMessageParams(Object... messageParams) {
        this.messageParams = messageParams;
    }

    public Object[] getMessageParams() {
        return messageParams;
    }

    public Throwable getCause() {
        return cause;
    }
}
