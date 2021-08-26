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
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_AGMS_USER_NETWORK_LIST_API = new ITAMApiServiceErrorCode("1105", "Failed to execute AGMS Network list API. Error is ");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_AGMS_USER_AG_API = new ITAMApiServiceErrorCode("1106", "Failed to execute AGMS User Asset Group API. Error is ");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_AGMS_IP_COUNT_API = new ITAMApiServiceErrorCode("1107", "Failed to execute AGMS IP Count API. Error is ");
    public static ITAMApiServiceErrorCode FAILED_TO_EXECUTE_AGMS_ADD_IP_API = new ITAMApiServiceErrorCode("1108", "Failed to execute AGMS Add IP API. Error is ");
    public static ITAMApiServiceErrorCode FAILED_TO_QUERY_DB_FOR_ACTIVATION = new ITAMApiServiceErrorCode("1109", "Failed to query db for fetching asset specific details for activation");
    public static ITAMApiServiceErrorCode ASSET_NOT_FOUND = new ITAMApiServiceErrorCode("1112", "Asset not found");
    public static ITAMApiServiceErrorCode VALIDATION_FAILED_ADD_IP_API=new ITAMApiServiceErrorCode("1110", "Asset Group is required for user role {}");
    public static ITAMApiServiceErrorCode NO_NETWORK_ASSIGNED=new ITAMApiServiceErrorCode("1111","No network is assigned to the user {}");


}
