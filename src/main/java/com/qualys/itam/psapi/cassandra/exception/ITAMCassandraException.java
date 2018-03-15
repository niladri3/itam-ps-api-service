package com.qualys.itam.psapi.cassandra.exception;

import com.qualys.itam.psapi.code.ErrorCode;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;

public class ITAMCassandraException extends ITAMDatabaseException {

    private ErrorCode errorCode;

    public ITAMCassandraException(ErrorCode errorCode, Throwable cause) {
        super(cause);
        this.errorCode = errorCode;
    }
}
