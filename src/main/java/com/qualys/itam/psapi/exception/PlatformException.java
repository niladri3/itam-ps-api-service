package com.qualys.itam.psapi.exception;

import com.qualys.itam.psapi.code.ErrorCode;
import org.slf4j.helpers.MessageFormatter;

public class PlatformException extends RuntimeException {

    private ErrorCode errorCode;
    private Throwable cause;
    private Object[] messageParams;

    public PlatformException(ErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public PlatformException(ErrorCode errorCode, Throwable cause) {
        this.errorCode = errorCode;
        this.cause = cause;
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