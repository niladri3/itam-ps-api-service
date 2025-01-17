package com.qualys.itam.psapi.service;

import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.dsservice.es.TrafficElasticSearchService;
import com.qualys.itam.psapi.dsservice.es.transformer.TransformerFactory;
import com.qualys.itam.psapi.provider.QueryProvider;
import com.qualys.itam.psapi.request.ElasticSearchRequest;
import com.qualys.itam.psapi.response.ActiveAssetResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.util.Constants;
import com.qualys.itam.psapi.util.ElasticUtils;
import com.qualys.itam.psapi.util.TrafficESUtilsV2;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static com.qualys.itam.psapi.config.ElasticSearchConfig.TRAFFIC_ES_TYPE;

/**
 * Created by shinge on 8/1/2019.
 * Updated by dkumar on 16/04/2020
 */
@Service
@Slf4j
public class ESServiceWrapper {
    @Autowired
    private TrafficElasticSearchService trafficElasticSearchService;

    @Autowired
    private ElasticSearchConfig esConfig;

    @Autowired
    private QueryProvider queryProvider;

    @Autowired
    private ElasticUtils elasticUtils;

    @Autowired
    private TrafficESUtilsV2 trafficESUtilsV2;

    @Autowired
    TransformerFactory transformerFactory;

    @Autowired
    PSCustomerIndexProvider psCustomerIndexProvider;


    public ListAPIResponse getTrafficDataForList(String customerUUID, String userUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) {

        ListAPIResponse trafficListRes = new ListAPIResponse();

        try {
            elasticUtils.isValidQQLFilter(filterQuery);
            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();
            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);
            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);
            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getTrafficDataForList to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            elasticSearchRequest.setPageNumber(pageNumber);
            elasticSearchRequest.setPageSize(pageSize);
            elasticSearchRequest.setSortParam(sort);
            log.debug("ElasticSearchRequest for method getTrafficDataForList for customer [{}] and query is  [{}]", customerUUID, elasticSearchRequest);

            trafficListRes = trafficElasticSearchService.getTrafficDataForList(elasticSearchRequest, customerUUID, startDate, endDate, TRAFFIC_ES_TYPE, indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("Exception occurred while fetching TrafficDataForList page for customer [{}], Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }

        return trafficListRes;
    }

    public ElasticResult getTotalUniqueAssetsInTrafficFlow(String customerUUID, String userUUID, String groupBy, String filterQuery, String startDate, String endDate) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            elasticUtils.isValidQQLFilter(filterQuery);
            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();
            //String userUUID = null;
            // String filterQuery = null;
            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);
            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);
            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getTotalUniqueAssets to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            if (groupBy == null) {
                elasticSearchRequest.setGroupBy(Constants.ASSETUUIDS_STR);
            } else {
                if (groupBy.equalsIgnoreCase(Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.ASSETUUID_STR) || groupBy.equalsIgnoreCase(Constants.DESTINATION_ASSET_STR + Constants.DOT_STR + Constants.ASSETUUID_STR)) {
                    elasticSearchRequest.setGroupBy(groupBy);
                }
            }

            elasticResult = trafficElasticSearchService.getTotalUniqueAssetsInTrafficFlow(elasticSearchRequest, customerUUID, TRAFFIC_ES_TYPE, indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("Exception occurred while fetching total unique assets for customer [{}] in traffic flow ", customerUUID, e);
        }

        return elasticResult;

    }


    public ElasticResult getGroupByCount(String customerUUID, String userUUID, String groupBy, String filter, String startDate, String endDate, Integer pageNumber, Integer pageSize) {

        ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();
        ElasticResult elasticResult = new ElasticResult();

        try {
            elasticUtils.isValidQQLFilter(filter);
            //String userUUID = null;
            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);
            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filter, startDate, endDate);
            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getGroupByCount to be sent to QQL  : [{}] for customer [{}]", modifiedFilterQuery, customerUUID);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            elasticSearchRequest.setPageNumber(pageNumber);
            elasticSearchRequest.setPageSize(pageSize);
            elasticSearchRequest.setGroupBy(groupBy);

            elasticResult = trafficElasticSearchService.getGroupByCount(elasticSearchRequest, customerUUID, TRAFFIC_ES_TYPE, indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("exception occurred while building the scoped tag query for customer [{}] and error is  ", customerUUID, e);
        }

        return elasticResult;

    }


    public ElasticResult getTrafficDetails(String customerUUID, String userUUID, String filter, String[] fieldToInclude, String sort,
                                           String startDate, String endDate, Integer pageNumber, Integer pageSize, String statusFlag) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            elasticUtils.isValidQQLFilter(filter);
            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();
            //String userUUID = null;
            String filterQuery = filter;
            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);
            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);
            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getTrafficDetails to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            elasticSearchRequest.setPageNumber(pageNumber);
            elasticSearchRequest.setPageSize(pageSize);
            elasticSearchRequest.setSortParam(sort);

            elasticResult = trafficElasticSearchService.getTrafficDetails(elasticSearchRequest, customerUUID, fieldToInclude, TRAFFIC_ES_TYPE, statusFlag, indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("Error while fetching traffic details for customer [{}] and error is ", customerUUID, e);
        }

        return elasticResult;

    }


    public ElasticResult getServiceFamily(String customerUUID, String userUUID, String filter, String groupBy, String startDate, String endDate, Integer pageNumber, Integer pageSize) {


        ElasticResult elasticResult = new ElasticResult();
        try {

            elasticUtils.isValidQQLFilter(filter);
            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();

            //String userUUID = null;
            String filterQuery = filter;

            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);

            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);

            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getServiceFamily to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            elasticSearchRequest.setPageNumber(pageNumber);
            elasticSearchRequest.setPageSize(pageSize);
            elasticSearchRequest.setGroupBy(groupBy);

            elasticResult = trafficElasticSearchService.getServiceFamily(elasticSearchRequest, customerUUID, TRAFFIC_ES_TYPE, indices.toArray(new String[indices.size()]));


        } catch (Exception e) {
            log.error("Error occurred while fetching the service family for customer [{}] and error is ", customerUUID, e);
        }

        return elasticResult;
    }

    public ActiveAssetResponse getActiveAsset(String customerUUID, String assetUUID, String startDate, String endDate) {

        ElasticResult elasticResult = new ElasticResult();
        ActiveAssetResponse activeAssetResponse = new ActiveAssetResponse();
        try {

            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();

            String userUUID = null;
            String filterQuery = " assetMergeHistory.assetUUID.keyword : " + assetUUID + " ";

            // List<String> indices = elasticUtils.getIndexNamesForTSRange(customerUUID, startDate, endDate);
            List<String> indices = new ArrayList<>();
            indices.add(psCustomerIndexProvider.getCustomerIndexName(customerUUID));
            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);

            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getActiveAsset  to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            activeAssetResponse = trafficElasticSearchService.getActiveAsset(elasticSearchRequest, customerUUID, esConfig.getEsPSAssetDocumentType(), indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("Error occurred while fetching the services for customer [{}] and error is ", customerUUID, e);
        }

        return activeAssetResponse;
    }


    public ElasticResult getGroupByResult(String customerUUID, String userUUID, String filter, String groupBy, String startDate, String endDate, Integer pageNumber, Integer pageSize) {

        ElasticResult elasticResult = new ElasticResult();
        try {

            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();

            String filterQuery = filter;

            List<String> indices = trafficESUtilsV2.getIndexNamesForTSRange(customerUUID, startDate, endDate);

            String modifiedFilterQuery = queryProvider.getScopedQuery(customerUUID, userUUID, filterQuery, startDate, endDate);

            modifiedFilterQuery = elasticUtils.replaceUserTokens(modifiedFilterQuery);
            log.info("Search filter for getGroupByResult to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticUtils.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }

            elasticSearchRequest.setPageNumber(pageNumber);
            elasticSearchRequest.setPageSize(pageSize);
            elasticSearchRequest.setGroupBy(groupBy);

            elasticResult = trafficElasticSearchService.getGroupByResult(elasticSearchRequest, customerUUID, TRAFFIC_ES_TYPE, indices.toArray(new String[indices.size()]));

        } catch (Exception e) {
            log.error("Error occurred while fetching the groupByResult for customer [{}] and error is ", customerUUID, e);
        }

        return elasticResult;
    }


}
