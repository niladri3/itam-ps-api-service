package com.qualys.itam.psapi.elasticsearch.code;

import com.qualys.itam.psapi.code.ErrorCode;

public class QQLValidationError extends ErrorCode {

    public static QQLValidationError QQL_INVALID_FILTER_EXCEPTION = new QQLValidationError("6001", "Invalid search filter.");
    public static QQLValidationError QQL_INVALID_SORT_PARAM_EXCEPTION = new QQLValidationError("6002", "Invalid sort param.");

    protected QQLValidationError(String errorCode, String message) {
        super(errorCode, message);
    }
}
