package com.qualys.itam.psapi.exception;

import com.qualys.itam.ps.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.code.ErrorCode;

public class ITAMCassandraException extends ITAMDatabaseException {

    private ErrorCode errorCode;

    public ITAMCassandraException(ErrorCode errorCode, Throwable cause) {
        super(cause);
        this.errorCode = errorCode;
    }
}
