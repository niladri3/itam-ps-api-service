package com.qualys.itam.psapi.exception;

public class ITAMDatabaseException extends Exception {

    public ITAMDatabaseException(String message) {
        super(message);
    }

    public ITAMDatabaseException(Throwable cause) {
        super(cause);
    }

    public ITAMDatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
