package com.qualys.itam.psapi.code;

public class ITAMConfigCommonErrorCode extends ErrorCode {

    private ITAMConfigCommonErrorCode(String errorCode, String message) {
        super(errorCode, message);
    }

    public static ITAMConfigCommonErrorCode UNABLE_TO_CONVERT_TO_JSON = new ITAMConfigCommonErrorCode("1169", "Unable to convert to json string");
    public static ITAMConfigCommonErrorCode UNABLE_TO_CONVERT_JSON_STRING_TO_LIST = new ITAMConfigCommonErrorCode("1170", "Unable to convert to json string");
    public static ITAMConfigCommonErrorCode UNABLE_TO_FILTER_ATTRIBUTES_FOR_JSON_RESPONSE = new ITAMConfigCommonErrorCode("1171", "Unable to filter attributes for json response");
    public static ITAMConfigCommonErrorCode UNABLE_TO_CONVERT_TO_MAP = new ITAMConfigCommonErrorCode("1172", "Unable to convert to map");

}