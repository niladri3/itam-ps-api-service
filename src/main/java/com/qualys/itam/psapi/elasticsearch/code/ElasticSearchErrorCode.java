package com.qualys.itam.psapi.elasticsearch.code;

import com.qualys.itam.psapi.code.ErrorCode;

public class ElasticSearchErrorCode extends ErrorCode {

    //Elastic exception
    public static ElasticSearchErrorCode ELASTIC_WRITE_EXCEPTION = new ElasticSearchErrorCode("5001", "Unable to write to Elasticsearch");
    public static ElasticSearchErrorCode ELASTIC_READ_EXCEPTION = new ElasticSearchErrorCode("5002", "Unable to read from Elasticsearch");
    public static ElasticSearchErrorCode ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION = new ElasticSearchErrorCode("5003", "Elasticsearch node not available");
    public static ElasticSearchErrorCode ELASTIC_CONFIGURATION_EXCEPTION = new ElasticSearchErrorCode("5004", "Elasticsearch configuration is not correct");

    // Add a common error code such sce
    protected ElasticSearchErrorCode(String errorCode, String message) {
        super(errorCode, message);
    }

    public static ElasticSearchErrorCode getInstance(String errorCode, String message) {
        return new ElasticSearchErrorCode(errorCode, message);
    }
}
