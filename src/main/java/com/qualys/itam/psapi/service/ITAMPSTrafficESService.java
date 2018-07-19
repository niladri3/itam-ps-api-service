package com.qualys.itam.psapi.service;

import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.elasticsearch.request.DateHistogramESRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.service.AbstractElasticService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.service.util.TrafficESUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by shinge on 6/13/2018.
 */
@Service
public class ITAMPSTrafficESService extends AbstractElasticService {

    @Autowired
    private ITAMAssetElasticSearchService itamAssetElasticSearchService;
    @Autowired
    private ElasticSearchService elasticSearchService;

    private static final String TRAFFIC_ES_TYPE = "pstraffic";

    private static final String TRAFFIC_STATIC_INDEX = "itam-ps-traffic-2018-01-01";

    public ElasticResult trafficHistogram(String customerUUID, List<String> leAssetIds, String filterQuery, String dateField, List<String> groupByList, String interval, String startTs, String endTs) {
        /*
            1. Find the list of doc_ids for given leAssetId.
            2. Find the list of traffic indices.
            3. Build ingress and egress histograms at interval of 5 mins? create a config for this interval?
         */

        List<String> trafficIndices = TrafficESUtils.getIndexNamesForTSRange(startTs, endTs);
        ElasticPaginationRequest esRequest = new ElasticPaginationRequest();

        // build and set filter
        String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, leAssetIds, filterQuery, startTs, endTs);
        modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setSortParam("[{\"timestamp\":\"asc\"}]");
        // set groupBy field list
        Map<String, GroupBYOperation> groupByTokenMap = new HashMap<String, GroupBYOperation>() {{
            for (String groupBy : groupByList) {
                put(groupBy, GroupBYOperation.SUM);
            }
        }};
        /*esRequest.setAggFields(groupByTokenMap);
        // set date field
        esRequest.setDateField(dateField);
        esRequest.setInterval(interval);
        esRequest.setNeedNestedTotalCount(false);*/
        ElasticResult elasticResult = elasticSearchService.paginationSearch(esRequest, TRAFFIC_ES_TYPE, TRAFFIC_STATIC_INDEX, trafficIndices.toArray(new String[trafficIndices.size()]));
        return elasticResult;
    }

    public ElasticResult countQueryForDiffAggTypes(String customerUUID, List<String> leAssetIds, String filterQuery, List<GroupByQuery> groupByList, String startTs, String endTs) {
        List<String> trafficIndices = TrafficESUtils.getIndexNamesForTSRange(startTs, endTs);
        ElasticSearchRequest esRequest = new ElasticSearchRequest();

        String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, leAssetIds, filterQuery, startTs, endTs);
        modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setGroupByQueryList(groupByList);
        esRequest.setNeedNestedTotalCount(false);
        ElasticResult elasticResult = elasticSearchService.countQueryForDiffAggTypes(esRequest, TRAFFIC_ES_TYPE, trafficIndices.toArray(new String [trafficIndices.size()]));
        return elasticResult;
    }


    public List<GenericGroupByIdResponseEntry> trafficTable(String customerUUID, List<String> leAssetIds, String filterQuery, String startTs, String endTs) {

        // TODO : What if empty?
        List<String> trafficIndices = TrafficESUtils.getIndexNamesForTSRange(startTs, endTs);
        ElasticSearchRequest esRequest = new ElasticSearchRequest();
        List<String> groupByTokenList = new ArrayList<String>() {{
            add("serviceFamily");
            add("detectedService");
            add("serverApplication");
            add("trafficAs");
            add("txBytes");
            add("rxBytes");
        }};
        esRequest.setGroupByList(groupByTokenList);

        String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, leAssetIds, filterQuery, startTs, endTs);
        modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setNeedNestedTotalCount(false);
        List<GenericGroupByIdResponseEntry> responseEntryList = elasticSearchService.countQueryWithTriFieldSubAggs(esRequest, TRAFFIC_ES_TYPE, trafficIndices.toArray(new String[trafficIndices.size()]));
        return responseEntryList;
    }

}
