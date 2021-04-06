package com.qualys.itam.psapi.service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Constants {

    public static final String UNKNOWN_ID = "-1";
    public static final String UNKNOWN_ARTIFACT_VALUE = "Unknown";
    public static final String UNIDENTIFIED_ARTIFACT_VALUE = "Unidentified";
    public static final List<String> UNIDENTIFIED_ARTIFACT_VALUES = Arrays.asList("UNIDENTIFIED","'UNIDENTIFIED'","`UNIDENTIFIED`");
    public static final List<String> STAR_ARTIFACT_VALUES = Arrays.asList("*");
    public static final List<String> FILTER_QRY_STR_ARTIFACT_VALUE = Arrays.asList("operatingSystem.typingConfidence:* AND","operatingSystem.typingConfidence:* and","AND operatingSystem.typingConfidence:*","and operatingSystem.typingConfidence:*");
    public static final List<String> HIGH_LOW_MEDIUM_ARTIFACT_VALUES = Arrays.asList("LOW","'LOW'","`LOW`","\"LOW\"","HIGH","'HIGH'","`HIGH`","\"HIGH\"","MEDIUM","'MEDIUM'","`MEDIUM`","\"MEDIUM\"");
    public static final String NA_ARTIFACT_VALUE = "NA";
    public static final String EMPTY_ARTIFACT_VALUE = "";
    public static final String ZERO_ARTIFACT_VALUE = "0";
    public static final String COUNT = "count";
    public static final String KEYWORD_STRING = "keyword";
    public static final String ASC = "asc";
    public static final String DESC = "desc";
    public static final String HYPHEN = "-";
    //feedback  related constants
    public static final String IN_PROGRESS = "INPROGRESS";
    public static final String FAILED_STR = "FAILED";
    public static final String FEEDBACK_SUCCESS_MSG_STR = "Feedback has been submitted successfully. Its IN PROGRESS status";

    public static final String ES_FIELD_DATE_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String ES_TRAFFIC_INDEX_NAME_DATE_PATTERN = "yyyy-MM-dd";
    public static final String TRAFFIC_STATIC_INDEX = "itam-ps-traffic-2018-01-01";
    public static final String TRAFFIC_ES_TYPE = "pstraffic";
    public static final String TRAFFIC_ES_TYPE_V2 = "traffic";
    public static final String TRAFFIC_VOLUME_SORT_PARAM = "[{\"timestamp\":\"asc\"}]";
    public static final String TRAFFIC_SORT_DESC = "[{\"startTime\":\"desc\"}]";
    public static final int ES_MAX_SEARCH_RECORDS_SIZE = 10000;

    //Named Query:
    public static final String SOURCE_ASSET_QUERY = "source";
    public static final String DESTINATION_ASSET_QUERY = "destination";


    public static Map<String, String> trafficSummaryTokens = new HashMap<String, String>(){{
        put("traffic.timestamp", "timestamp");
        put("traffic.total", "total");
        put("traffic.ingress", "rxBytes");
        put("traffic.egress", "txBytes");
        put("traffic.port", "serverPort");
        put("traffic.protocol", "protocol");
        put("traffic.service", "detectedService");
        put("traffic.application", "serverApplication");
        put("traffic.family", "serviceFamily");
        put("traffic.type", "trafficAs");
    }};
    public static Map<String, String> trafficSummaryTokensV2 = new HashMap<String, String>(){{
        put("traffic.timestamp", "startTime");
        put("traffic.total", "total");
        put("traffic.ingress", "rxBytes");
        put("traffic.egress", "txBytes");
        put("traffic.port", "destinationAsset.port");
        put("traffic.protocol", "protocol");
        put("traffic.service", "detectedService");
        put("traffic.application", "serverApplication");
        put("traffic.family", "serviceFamily");
//        put("traffic.type", "trafficAs");
        put("trafficAs", "traffic.type");
    }};
    public static Map<String, String> openPortsSummaryTokens = new HashMap<String, String>(){{
        put("openPorts.port", "openPorts.port");
        put("openPorts.protocol", "openPorts.protocol");
        put("openPorts.detectedService", "openPorts.detectedService");
        put("openPorts.description", "openPorts.description");
        put("openPorts.firstFound", "openPorts.timestamp");
        put("openPorts.lastFound", "openPorts.timestamp");
    }};

    public static Map<String, String> portsTrafficTokens = new HashMap<String, String>(){{
        put("openPorts.port", "destinationAsset.port");
        put("openPorts.protocol", "protocol");
        put("openPorts.detectedService", "detectedService");
        put("openPorts.description", "detectedServiceDescription");
    }};
    public static Map<String, String> portsTrafficTokensV2 = new HashMap<String, String>(){{
        put("openPorts.port", "serverPort");
        put("openPorts.protocol", "protocol");
        put("openPorts.detectedService", "detectedService");
        put("openPorts.description", "detectedServiceDescription");
    }};
    // asset sort tokens
    public static final String ORDERBYASSET_NAME = "asset";
    public static final String ORDERBYASSET_INVENTORY_LASTUPDATED = "inventory";
    public static final String ORDERBYASSET_HW_FULLNAME = "product";
    public static final String ORDERBYASSET_OS_FULLNAME = "operatingSystem";
    public static final String ORDERBYASSET_LAST_LOGIN_USER = "lastLoginInUser";

    /**
     * THis limit is used to decide the terms aggregation 'size' value which affects the number of terms/buckets returned by ES query.
     * Used for assets.
     */
    public static final Number ASSET_BUCKETS_DEFAULT_LIMIT = 100;

    //Metric constants

    public static final String UNDERSCORE_BLANK_STR="_blank";
}
