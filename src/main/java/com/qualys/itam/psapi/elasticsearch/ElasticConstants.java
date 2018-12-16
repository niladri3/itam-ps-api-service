package com.qualys.itam.psapi.elasticsearch;
/**
 * This class holds the various constants used while building ES queries or aggregations.
 * Created by dkumar on 12/03/2018.
 */

public class ElasticConstants {

    public static final String type = "type";
    public static final String ASC = "asc";
    public static final String DESC = "desc";
    public static final String COUNT = "count";
    public static final String COUNT_ASC = "count_asc";
    public static final String COUNT_DESC = "count_desc";
    public static final String PROPERTIES = "properties";
    public static final String DATE_STR = "date";
    public static final String ID = "id";
    public static final String NESTED_STR = "nested";
    public static final String TEXT_STR = "text";
    public static final String KEYWORD_STRING = "keyword";
    public static final String ES_CUSTOMERID_PROPERTY_NAME = "customerId";
    public static final String ES_LEASSETID_PROPERTY_NAME = "leAssetId";
    public static final String ES_ASSETUUID_PROPERTY_NAME = "assetUUID";

    public static final String ITAM_FILTERED_AGGREGATION_NAME = "filtered";
    public static final String TOTAL_COUNT_AGGREGATION_SUFFIX = ".terms";
    public static final String MULTIFIELD_TERMS_AGGREGATION_NAME = "multifield.terms";

    public static final long CARDINALITY_PRECISION_THRESHOLD = 40000;
    //public static final int TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE = 100000;
    public static final int TERMS_AGGREGATION_SIZE_FIELD_MAX_VALUE = 50000;
    public static Number DEFAULT_LIMIT = -1;

}
