package com.qualys.itam.psapi.util;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Constants {

    public static final String UNKNOWN_ID = "-1";
    public static final String UNKNOWN_ARTIFACT_VALUE = "Unknown";
    public static final List<String> UNIDENTIFIED_ARTIFACT_VALUES = Arrays.asList("UNIDENTIFIED","'UNIDENTIFIED'","`UNIDENTIFIED`");
    public static final List<String> STAR_ARTIFACT_VALUES = Arrays.asList("*");
    public static final List<String> FILTER_QRY_STR_ARTIFACT_VALUE = Arrays.asList("operatingSystem.typingConfidence:* AND","operatingSystem.typingConfidence:* and","AND operatingSystem.typingConfidence:*","and operatingSystem.typingConfidence:*");
    public static final List<String> HIGH_LOW_MEDIUM_ARTIFACT_VALUES = Arrays.asList("LOW","'LOW'","`LOW`","\"LOW\"","HIGH","'HIGH'","`HIGH`","\"HIGH\"","MEDIUM","'MEDIUM'","`MEDIUM`","\"MEDIUM\"");
    public static final String NA_ARTIFACT_VALUE = "NA";
    public static final String EMPTY_ARTIFACT_VALUE = "";
    public static final String COUNT = "count";

    public static final String TEXT_STR = "text";
    public static final String KEYWORD_STRING = "keyword";
    public static final String ASC = "asc";
    public static final String DESC = "desc";
    public static final String HYPHEN = "-";

    public static final String ES_FIELD_DATE_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String ES_TRAFFIC_INDEX_NAME_DATE_PATTERN = "yyyy-MM-dd";
    public static final String TRAFFIC_ES_TYPE_V2 = "traffic";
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
    public static Map<String, String> portsTrafficTokensV2 = new HashMap<String, String>(){{
        put("openPorts.port", "serverPort");
        put("openPorts.protocol", "protocol");
        put("openPorts.detectedService", "detectedService");
        put("openPorts.description", "detectedServiceDescription");
    }};

    //Metric constants

    public static final String UNDERSCORE_BLANK_STR="_blank";
    public static final String DOT_STR = ".";
    public static final String MAC_ADDRESS_STR = "macAddress";
    public static final String MANUFACTURER_STR = "manufacturer";
    public static final String GATEWAY_IP_STR = "gatewayIp";
    public static final String LABELS_STR = "labels";
    public static final String ASSET_STATUS_STR = "assetStatus";
    public static final String SERVER_STR = "server";
    public static final String CLIENT_STR = "client";
    public static final String NAME_STR = "name";
    public static final String COLON_STR = ":";
    public static final String INTERNAL_STR = "INTERNAL";
    public static final String EXTERNAL_STR = "EXTERNAL";

    //Method Name constants

    public static final String SERVICE_FAMILY_METHOD_STR = "getServiceFamily";
    public static final String TRAFFIC_DETAILS_METHOD_STR = "getTrafficDetails";
    public static final String GROUP_BY_COUNT_METHOD_STR = "getGroupByCount";
    public static final String TOTAL_UNIQUE_ASSET_METHOD_STR = "getTotalUniqueAssetsInTrafficFlow";
    public static final String TRAFFIC_LIST_METHOD_STR = "getTrafficDataForList";

    //Aggregation Constants

    public static final String SERVICE_FAMILY_STR = "serviceFamily";
    public static final String DETECTED_SERVICE_STR = "detectedService";
    public static final String ACTIVE_ASSET_METHOD_STR = "getActiveAsset";
    public static final String TOTAL_BYTES_STR = "totalBytes";
    public static final String TRAFFIC_DOT_SERVICE_STR = "traffic.service";
    public static final String TRAFFIC_DOT_FAMILY_STR = "traffic.family";
    public static final String SOURCE_ASSET_AGGS_STR = "sourceAssetsAggs";
    public static final String ASSETUUIDS_STR = "assetUUIDs";
    public static final String AGGS_STR = "aggs";
    public static final String SOURCE_ASSET_DOT_TAG_IDS_STR = "sourceAsset.tagIds";
    public static final String DESTINATION_ASSET_DOT_TAG_IDS_STR = "destinationAsset.tagIds";
    public static final String DEFAULT_GROUP_BY_TOKEN_STR = "defaultGroupByToken";
    public static final String DEFAULT_GROUP_BY_TOKENS_STR = "defaultGroupByTokens";
    public static final String FROM_DATE_STR = "fromDate";
    public static final String TO_DATE_STR = "toDate";
    public static final String START_TIME_STR = "startTime";
    public static final String END_TIME_STR = "endTime";
    public static final String STC_STR = "stc";
    public static final String CTS_STR = "cts";
    public static final String CTS_TXPACKETS_STR = "ctsPackets";
    public static final String STC_RXPACKETS_STR = "stcPackets";
    public static final String TOTAL_TRAFFIC_STR = "totalTraffic";
    public static final String TXBYTES_STR = "txBytes";
    public static final String RXBYTES_STR = "rxBytes";
    public static final String TXPKTS_STR = "txPkts";
    public static final String RXPKTS_STR = "rxPkts";
    public static final String HASH_STR  = "#";
    public static final String TRAFFIC_DETAILS_STR = "TrafficDetails";
    public static final String TRAFFIC_VOLUME_STR  = "TrafficVolume";
    public static final String UNIQUE_ASSET_COUNT_STR = "uniqueAssetCount";
    public static final String PROTOCOL_STR = "protocol";
    public static final String FLOW_COUNT_STR  = "flowCount";
    public static final String DESTINATION_DOT_PORT = "destinationAsset.port";
    public static final String SOURCE_DOT_ADDRESS = "sourceAsset.address";
    public static final String DESTINATION_DOT_ADDRESS = "destinationAsset.address";
    public static final String SOURCE_ASSET_DOT_ASSETUUID = "sourceAsset.assetUUID";
    public static final String DESTINATION_ASSET_DOT_ASSETUUID = "destinationAsset.assetUUID";
    // public static final String CLIENT_STR = "client";
    //public static final String SERVER_STR = "server";
    public static final String SERVICE_APP_FAMILY_TOKEN_STR = "serviceAppFamilyToken";
    public static final String CLIENT_COUNT_STR = "clientCount";
    public static final String SERVER_COUNT_STR = "serverCount";
    public static final String CUSTOMER_UUID_STR= "customerUUID";
    public static final String ASSET_NAME_STR = "assetName";
    // public static final String ASSET_STATUS_STR = "assetStatus";
    public static final String HW_CATEGORY_STR = "hwCategory";
    public static final String OS_CATEGORY_STR = "osCategory";
    public static final String SERVER_DEFAULT_GROUP_BY_TOKEN_STR = "serverGroupByToken";
    public static final String CLIENT_DEFAULT_GROUP_BY_TOKEN_STR = "clientGroupByToken";
    public static final String SOURCE_ASSET_STR = "sourceAsset";
    public static final String SERVER_ASSETUUID_STR = "serverAssetUUID";
    public static final String IP_ADDRESS_STR = "ipAddress";
    public static final String DESTIONATION_DOT_ADDRESS = "destinationAsset.address";
    //public static final String SOURCE_ASSET_STR = "sourceAsset";
    public static final String DESTINATION_ASSET_STR = "destinationAsset";
    public static final String ASSETUUID_STR = "assetUUID";
    public static final String CARDINALITY_AGGS_STR = "cardinalityAggs";









    public final static Map<String ,String > groupByMap = new HashMap<String,String>(){{
        put("client.type","sourceAsset.assetStatus");
        put("sourceAsset.assetStatus","sourceAsset.assetStatus");
        put("client.name","sourceAsset.name");
        put("sourceAsset.name","sourceAsset.name");
        put("client.tags.name","sourceAsset.tagIds");
        put("sourceAsset.tagIds","sourceAsset.tagIds");
        put("client.hardware.category","sourceAsset.hardware.category");
        put("sourceAsset.hardware.category","sourceAsset.hardware.category");
        put("client.operatingSystem.category","sourceAsset.operatingSystem.category");
        put("sourceAsset.operatingSystem.category","sourceAsset.operatingSystem.category");
        put("server.type","destinationAsset.assetStatus");
        put("destinationAsset.assetStatus","destinationAsset.assetStatus");
        put("server.name","destinationAsset.name");
        put("destinationAsset.name","destinationAsset.name");
        put("server.tags.name","destinationAsset.tagIds");
        put("destinationAsset.tagIds","destinationAsset.tagIds");
        put("server.hardware.category","destinationAsset.hardware.category");
        put("destinationAsset.hardware.category","destinationAsset.hardware.category");
        put("server.operatingSystem.category","destinationAsset.operatingSystem.category");
        put("destinationAsset.operatingSystem.category","destinationAsset.operatingSystem.category");
        put("traffic.family", "serviceFamily");
        put("traffic.service", "detectedService");
        put("serviceFamily", "serviceFamily");
        put("detectedService", "detectedService");
        put("clientAsset", "sourceAsset.assetUUID");
        put("sourceAsset.assetUUID", "sourceAsset.assetUUID");
        put("serverAsset","destinationAsset.assetUUID");
        put("destinationAsset.assetUUID","destinationAsset.assetUUID");
        put("server","server");
    }};
}
