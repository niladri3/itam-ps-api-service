package com.qualys.itam.psapi.elasticsearch.exception;

import com.qualys.itam.psapi.code.ErrorCode;

public class ElasticsearchConfigurationException extends RuntimeException {

    private ErrorCode errorCode;

    public ElasticsearchConfigurationException(ErrorCode errorCode, String errorMessage) {
        super(errorMessage);
    }

    public ElasticsearchConfigurationException(ErrorCode errorCode, String errorMessage, Throwable cause) {
        super(errorMessage, cause);
        this.errorCode = errorCode;
    }
}

