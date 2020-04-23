package com.qualys.itam.psapi.elasticsearch.request;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

public class ElasticSearchAggregationRequest extends ElasticSearchRequest {
    @Getter
    @Setter
    protected Map<String,String> customAggregationBucket;
    /*
    kay value, for mapping aggregation name to required value
    */

    @Getter
    @Setter
    protected Map<String,String> customAggregationBucketMapping;
}
