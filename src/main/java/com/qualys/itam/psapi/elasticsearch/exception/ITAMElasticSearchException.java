package com.qualys.itam.psapi.elasticsearch.exception;

import com.qualys.itam.psapi.code.ErrorCode;
import lombok.Getter;

/**
 * TODO : Make compile time exception
 */
public class ITAMElasticSearchException extends RuntimeException {

    @Getter
    private ErrorCode errorCode;

    public ITAMElasticSearchException(ErrorCode errorCode, String errorMessage) {
        super(errorMessage);
        this.errorCode = errorCode;
    }

    public ITAMElasticSearchException(String errorMessage, Throwable cause) {
        super(errorMessage, cause);
    }

    public ITAMElasticSearchException(ErrorCode errorCode, String errorMessage, Throwable cause) {
        super(errorMessage, cause);
        this.errorCode = errorCode;
    }

    public ITAMElasticSearchException(String errorMessage) {
        super(errorMessage);
    }
}
