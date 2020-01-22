package com.qualys.itam.psapi.util;

import com.qualys.itam.psapi.code.ErrorCode;

public class ITAMApiServiceErrorCode extends ErrorCode {
    private ITAMApiServiceErrorCode(String errorCode, String message) {
        super(errorCode, message);
    }

    //itam-api-service
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_SEARCH_QUERY = new ITAMApiServiceErrorCode("1101", "Failed to execute search query. {}");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_FIND_BY_ID_QUERY = new ITAMApiServiceErrorCode("1102", "Failed to execute query for find by id. {}");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_COUNT_QUERY = new ITAMApiServiceErrorCode("1103", "Failed to execute count query. {}");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_TAG_SCOPE_PORTAL_API = new ITAMApiServiceErrorCode("1104", "Failed to execute portal API for getting scoped tags. {}");


}
