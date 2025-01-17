package com.qualys.itam.psapi.dsservice.es;

import com.qualys.elasticsearch.search.SearchQuery;
import com.qualys.elasticsearch.service.ElasticSearchFactory;
import com.qualys.elasticsearch.service.SearchQueryService;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.error.ITAMApiServiceErrorCode;
import com.qualys.itam.psapi.provider.ElasticAggregationProvider;
import com.qualys.itam.psapi.provider.ElasticSearchPasedResultProvider;
import com.qualys.itam.psapi.provider.QueryProvider;
import com.qualys.itam.psapi.request.ElasticSearchRequest;
import com.qualys.itam.psapi.response.ActiveAssetResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.util.Constants;
import com.qualys.itam.psapi.util.ElasticUtils;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.support.IndicesOptions;
import org.elasticsearch.client.Client;
import org.elasticsearch.index.query.QueryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Created by shinge on 7/31/2019.
 */
@Slf4j
@Service
public class TrafficElasticSearchService {

    @Autowired
    protected Client client;
    @Autowired
    protected ElasticSearchConfig esConfig;

    @Autowired
    private ElasticAggregationProvider elasticAggregationProvider;

    @Autowired
    private ElasticSearchFactory esFactory;

    @Autowired
    private QueryProvider queryProvider;
    @Autowired
    private ElasticSearchPasedResultProvider elasticSearchPasedResultProvider;

    @Autowired
    private ElasticUtils elasticUtils;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;


    private SearchResponse executeEsQuery(SearchRequestBuilder searchRequestBuilder, String customerUUID, String methodName, String... indices) throws Exception {

        SearchResponse response = null;
        try {
            Instant startTime = Instant.now();
            response = searchRequestBuilder.execute().actionGet();
            log.debug("Es response for customer [{}] invoked from [{}] is [{}]", customerUUID, methodName, response);
            Instant endTime = Instant.now();
            Long timeElapsed = Duration.between(startTime, endTime).toMillis();
            log.info("Time taken to execute ES query  for customer [{}] and call from  method " + methodName + " and startIndex is  [{}] and endIndex is [{}]  " +
                    "is [{}] in millis ", customerUUID, indices[0], indices[indices.length - 1], timeElapsed);
        } catch (Exception e) {
            monitoringConfig.getEsExecutionExceptionTagCounter().increment(methodName);
            log.error("Elastic search query failed to execute  for customer[{}] and call from method " + methodName + " , Exception  is ", customerUUID, e);
            throw e;
        }

        return response;

    }

    public ListAPIResponse getTrafficDataForList(ElasticSearchRequest elasticSearchRequest, String customerUUID, String startDate, String endDate, String type, String... indices) {

        ListAPIResponse trafficListRes = new ListAPIResponse();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);
            searchRequestBuilder.addAggregation(elasticAggregationProvider.buildDefaultAggsForTrafficListAPI());
            log.info("Firing query for getTrafficDataForList : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.TRAFFIC_LIST_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getListApiEsTimer().record(processingTime, TimeUnit.NANOSECONDS);
            } catch (Exception e) {
                log.error("Elastic search query failed to execute to get TrafficDataForList for customer [{}], Error Message: [{}], exception  is ", customerUUID, e.getMessage(), e);
            }
            //customerUUIID has been passed for logging that customer
            trafficListRes = elasticSearchPasedResultProvider.parseListAPIResponse(response, customerUUID);

        } catch (Exception e) {
            log.error("Error occurred while fetching TrafficDataForList for customer [{}], Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }

        return trafficListRes;
    }

    public ElasticResult getTotalUniqueAssetsInTrafficFlow(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String... indices) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);
            // searchRequestBuilder.setFrom(esConfig.getGroupByListPageTermsMaxSize());
            searchRequestBuilder.addAggregation(elasticAggregationProvider.buildAggForTotalUniqueAssets(elasticSearchRequest.getGroupBy()));
            log.info("Firing query in getTotalUniqueAssets  : [{}] ", searchRequestBuilder);
            SearchResponse response = null;
            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.TOTAL_UNIQUE_ASSET_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                if (elasticSearchRequest.getGroupBy() != null) {
                    monitoringConfig.getTotalUniqueAssetsApiTagEsTimer().record(elasticSearchRequest.getGroupBy(), processingTime);
                } else {
                    monitoringConfig.getTotalUniqueAssetsApiTagEsTimer().record(Constants.UNDERSCORE_BLANK_STR, processingTime);
                }
            } catch (Exception e) {
                log.error("Elastic search query failed to execute to get totalUniqueAssets for customer[{}], Error Message: [{}], exception is ", customerUUID, e.getMessage(), e);
            }
            //customerUUID is passing to parse method only for logging purpose so that it could be helpful for debugging the code
            elasticResult = elasticSearchPasedResultProvider.parseTotalUniqueAssetCountEsResponse(response, customerUUID);

        } catch (Exception e) {
            log.error("Exception occurred while fetching total unique assets for customer [{}], Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }
        return elasticResult;
    }

    public ElasticResult getGroupByCount(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String... indices) {
        ElasticResult elasticResult = new ElasticResult();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);
            searchRequestBuilder.addAggregation(elasticAggregationProvider.buildAggForTrafficAPIFacetSearchAPI(elasticSearchRequest.getGroupBy()));
            log.info("Firing query  for groupByCount : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.GROUP_BY_COUNT_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getGroupByCountApiTagEsTimer().record(elasticSearchRequest.getGroupBy(), processingTime);
            } catch (Exception e) {
                log.error("Elastic search query failed to execute to get groupByCount [{}] for customer[{}], Error Message: [{}], exception is", elasticSearchRequest.getGroupBy(), customerUUID, e.getMessage(), e);
            }

            elasticResult = elasticSearchPasedResultProvider.parseGroupByCountEsResponse(response, customerUUID);

        } catch (Exception e) {
            log.error("Exception occurred while getting groupByCount [{}] for customer [{}], Error Message: [{}] :", elasticSearchRequest.getGroupBy(), customerUUID, e.getMessage(), e);
        }

        return elasticResult;
    }


    public ElasticResult getTrafficDetails(ElasticSearchRequest elasticSearchRequest, String customerUUID, String[] fieldToInclude, String type, String statusFlag, String... indices) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(fieldToInclude, null);
            if (elasticSearchRequest.getPageSize() > 0) {
                searchRequestBuilder.setFrom(elasticSearchRequest.getPageNumber() * elasticSearchRequest.getPageSize());
                searchRequestBuilder.setSize(elasticSearchRequest.getPageSize());
            }
            String sortParam = elasticSearchRequest.getSortParam();
            if (sortParam != null) {
                LinkedHashMap<String, String> sortParamMap = elasticUtils.convertMultiJsonToMap(sortParam);
                elasticUtils.setSortParamInEsBuilder(searchRequestBuilder, sortParamMap);
            }
            log.info("Firing query  for getTrafficDetails : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.TRAFFIC_DETAILS_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                if (statusFlag.equalsIgnoreCase(Constants.TRAFFIC_DETAILS_STR)) {
                    monitoringConfig.getTrafficDetailsApiEsTimer().record(processingTime, TimeUnit.NANOSECONDS);
                } else if (statusFlag.equalsIgnoreCase(Constants.TRAFFIC_VOLUME_STR)) {
                    monitoringConfig.getTrafficVolumeApiEsTimer().record(processingTime, TimeUnit.NANOSECONDS);
                }
            } catch (Exception e) {
                log.error("Elastic search query failed to execute to get trafficDetails for customer[{}], Error Message: [{}],  exception is", customerUUID, e.getMessage(), e);
            }

            elasticResult = elasticSearchPasedResultProvider.parseTrafficDetailsEsResponse(response, statusFlag, customerUUID);

        } catch (Exception e) {
            log.error("Exception occurred while fetching the trafficDetails for customer [{}], Error Message: [{}], exception is ", customerUUID, e.getMessage(), e);
        }

        return elasticResult;

    }


    public ElasticResult getServiceFamily(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String... indices) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);
            searchRequestBuilder.addAggregation(elasticAggregationProvider.buildAggForServiceFamilyTotalBytes(elasticSearchRequest.getGroupBy()));
            log.info("Firing query  for getServiceFamily : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.SERVICE_FAMILY_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getServiceFamilyApiTagEsTimer().record(elasticSearchRequest.getGroupBy(), processingTime);
            } catch (Exception e) {
                log.error("Elastic search query failed to execute in getServiceFamily for customer[{}], Error Message: [{}], exception is ", customerUUID, e.getMessage(), e);
            }

            elasticResult = elasticSearchPasedResultProvider.parseServiceFamilyTotalBytesGrpByESResponse(response, customerUUID, elasticSearchRequest.getGroupBy());

        } catch (Exception e) {
            log.error("Error occurred while fetching group by serviceFamily and totalBytes for customer [{}], Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }

        return elasticResult;
    }


    public ActiveAssetResponse getActiveAsset(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String... indices) {
        ActiveAssetResponse activeAssetResponse = new ActiveAssetResponse();
        try {
            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            log.info("Firing query  for getActiveAsset : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.ACTIVE_ASSET_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getActiveAssetApiTimer().record(processingTime, TimeUnit.NANOSECONDS);
            } catch (Exception e) {
                log.error("Elastic search query failed to execute in activeAssets for customer[{}] , Error Message: [{}], Error : ", customerUUID, e.getMessage(), e);
            }

            activeAssetResponse = elasticSearchPasedResultProvider.parseActiveAssetESResponse(response, customerUUID);

        } catch (Exception e) {
            log.error("Error occurred while fetching the activeAssets from ES for customer [{}], Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }

        return activeAssetResponse;

    }

    public ElasticResult getGroupByResult(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String... indices) {

        ElasticResult elasticResult = new ElasticResult();
        try {

            SearchRequestBuilder searchRequestBuilder = buildElasticSearchRequestBuilder(elasticSearchRequest, customerUUID, type, indices);
            searchRequestBuilder.setFetchSource(false);
            searchRequestBuilder.setSize(0);
            searchRequestBuilder.addAggregation(elasticAggregationProvider.buildGroupByQuery(elasticSearchRequest.getGroupBy()));

            log.info("Firing query  for getGroupByResult : " + searchRequestBuilder);
            SearchResponse response = null;

            try {
                long processingStartTime = System.nanoTime();
                response = executeEsQuery(searchRequestBuilder, customerUUID, Constants.SERVICE_FAMILY_METHOD_STR, indices);
                long processingTime = System.nanoTime() - processingStartTime;
                monitoringConfig.getGroupByApiTagEsTimer().record(elasticSearchRequest.getGroupBy(), processingTime);
            } catch (Exception e) {
                log.error("Elastic search query failed to execute in getGroupByResult for customer[{}] , , Error Message: [{}] , Exception : ", customerUUID, e.getMessage(), e);
            }

            //if(elasticSearchRequest.getGroupBy().equalsIgnoreCase(Constants.DETECTED_SERVICE_STR)) {
            elasticResult = elasticSearchPasedResultProvider.groupByResultEsResponse(response, customerUUID, elasticSearchRequest.getGroupBy());
            // }

        } catch (Exception e) {
            log.error("Error occurred while getting the group by result for customer [{}] and groupBy [{}] is ", customerUUID, elasticSearchRequest.getGroupBy(), e);
        }

        return elasticResult;
    }

    private SearchRequestBuilder buildElasticSearchRequestBuilder(ElasticSearchRequest elasticSearchRequest, String customerUUID, String type, String[] indices) {

        Integer pageNumber = elasticSearchRequest.getPageNumber();
        Integer pageSize = elasticSearchRequest.getPageSize();

        try {
            log.debug("Preparing SearchRequestBuilder");
            SearchRequestBuilder searchRequestBuilder = client.prepareSearch(indices).
                    setIndicesOptions(IndicesOptions.fromOptions
                            (true, true, true, true));

            if (type != null) {
                searchRequestBuilder.setTypes(type);
            }

            if (elasticSearchRequest.getFilter() != null) {
                try {
                    SearchQuery searchQuery = SearchQuery.builder().qqlQuery(elasticSearchRequest.getFilter()).offset(pageNumber * pageSize).limit(pageSize).build();

                    SearchQueryService service = esFactory.getSearchQueryService();
                    QueryBuilder builder = service.retrieveSearchBuilder(searchQuery, type, esConfig.getIndexKeyMap(), queryProvider.getFilterComposerForTagExpansion(customerUUID), null);
                    if (builder != null)
                        searchRequestBuilder.setQuery(builder);
                } catch (Exception e) {
                    throw new ITAMElasticSearchException(ITAMApiServiceErrorCode.QQL_INVALID_FILTER_EXCEPTION, e.getMessage());
                }
            }

            return searchRequestBuilder;

        } catch (Exception e) {
            log.error("Error occurred while creating the builder for query is ", e);
        }

        return null;
    }


}
