package com.qualys.itam.psapi.service;

import com.codahale.metrics.Timer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.service.AbstractElasticService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.model.Cassandra.DestinationPort;
import com.qualys.itam.psapi.model.elasticsearch.TrafficDetails;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.service.util.TrafficESUtils;
import com.qualys.itam.psapi.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Created by shinge on 6/13/2018.
 */
@Service
@Slf4j
@Deprecated //Deprecated since a parallel class for Traffic V2 is added.
public class ITAMPSTrafficESService extends AbstractElasticService {

    @Autowired
    private ElasticSearchService elasticSearchService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Value("${elasticsearch.traffic.static.index.name:itam-traffic-idx1-v1}")
    private String esTrafficStaticIndexName;

    @Autowired
    private TrafficESUtils trafficESUtils;

    @Autowired
    private ObjectMapper objectMapper;

    public ElasticResult trafficVolume(String customerUUID, List<String> assetUUIDs, String filterQuery, String dateField, List<String> groupByList, String interval, String startTs, String endTs) {

        // Find the list of traffic indices.
        ElasticResult elasticResult = new ElasticResult();
        try {
            elasticSearchService.isValidQQLFilter(filterQuery);
            List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID, startTs, endTs);
            ElasticPaginationRequest esRequest = new ElasticPaginationRequest();


        // build and set filter
        String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, assetUUIDs, filterQuery, startTs, endTs);
        modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
        modifiedQuery = manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setPageSize(Constants.ES_MAX_SEARCH_RECORDS_SIZE);
        // Set sort param
        esRequest.setSortParam(Constants.TRAFFIC_VOLUME_SORT_PARAM);
        esRequest.setNeedNestedTotalCount(false);
        elasticResult = elasticSearchService.paginationSearch(esRequest, Constants.TRAFFIC_ES_TYPE, esTrafficStaticIndexName, null,null,trafficIndices.toArray(new String[trafficIndices.size()]));

        }catch (Exception e){
            log.error("Error occurred while getting the trafficVolume for customer [{}] is ", customerUUID, e);
            throw  e;
        }

        return elasticResult;
    }

    public ElasticResult countQueryForDiffAggTypes(String customerUUID, List<String> assetUUIDs, String filterQuery, List<GroupByQuery> groupByList, String startTs, String endTs) {
        ElasticResult elasticResult = new ElasticResult();

        try {
            elasticSearchService.isValidQQLFilter(filterQuery);
            List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID, startTs, endTs);
            ElasticSearchRequest esRequest = new ElasticSearchRequest();

            String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, assetUUIDs, filterQuery, startTs, endTs);
            modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
            modifiedQuery = manipulateTrafficValues(modifiedQuery);
            esRequest.setFilter(modifiedQuery);
            esRequest.setGroupByQueryList(groupByList);
            esRequest.setNeedNestedTotalCount(false);

            Instant esStartTime = Instant.now();
            elasticResult = elasticSearchService.countQueryForDiffAggTypes(esRequest, Constants.TRAFFIC_ES_TYPE, trafficIndices.toArray(new String[trafficIndices.size()]));

            Instant esEndTime = Instant.now();
            long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
            log.info("Time taken to fetch total traffic from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        }catch (Exception e){
            log.error("Error occurred in countQueryForDiffAggTypes for customer [{}] is  ", customerUUID, e);
            throw e;
        }
        return elasticResult;
    }


    public List<GenericGroupByIdResponseEntry> trafficTable(String customerUUID, List<String> assetUUIDs, String filterQuery, String startTs, String endTs) {

        // TODO : What if empty?
        List<GenericGroupByIdResponseEntry> responseEntryList = new ArrayList<>();
        try {

            elasticSearchService.isValidQQLFilter(filterQuery);
            List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID, startTs, endTs);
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

            String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, assetUUIDs, filterQuery, startTs, endTs);
            modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
            modifiedQuery = manipulateTrafficValues(modifiedQuery);
            esRequest.setFilter(modifiedQuery);
            esRequest.setNeedNestedTotalCount(false);
            responseEntryList = elasticSearchService.countQueryWithTriFieldSubAggs(esRequest, Constants.TRAFFIC_ES_TYPE, trafficIndices.toArray(new String[trafficIndices.size()]));
            responseEntryList = readExpandedRows(responseEntryList, customerUUID, assetUUIDs, modifiedQuery, startTs, endTs, trafficIndices);
        }catch (Exception e){
            log.error("Error occurred in traffic table for customer [{}] is ", customerUUID, e);
        }
        return responseEntryList;
    }


    private List<GenericGroupByIdResponseEntry> readExpandedRows(List<GenericGroupByIdResponseEntry> responseEntries, String customerUUID, List<String> assetUUIDs, String filterQuery, String startTs, String endTs, List<String> trafficIndices) {
        if (CollectionUtils.isNullOrEmpty(responseEntries)) {
            return responseEntries;
        }

        for (GenericGroupByIdResponseEntry entry : responseEntries) {
            LinkedHashMap<String, String> fieldsMap = (LinkedHashMap)entry.getFields();
            List<TrafficDetails> trafficDetailsList = new ArrayList<>();
            // TODO : To use input query
            String query = TrafficESUtils.buildSummaryTableExpandedRowsQuery(filterQuery, customerUUID,
                    assetUUIDs,
                    fieldsMap.get("serverApplication"),
                    fieldsMap.get("serviceFamily"),
                    fieldsMap.get("detectedService"),
                    fieldsMap.get("trafficAs"),
                    startTs,
                    endTs);

            ElasticPaginationRequest esRequest = new ElasticPaginationRequest();
            esRequest.setFilter(query);
            // TODO : Note : Reads 10K records. This number also looks big considering UI.
            esRequest.setPageNumber(0);
            esRequest.setPageSize(10000);
            ElasticResult elasticResult = elasticSearchService.paginationSearch(esRequest, Constants.TRAFFIC_ES_TYPE, esTrafficStaticIndexName,null, null,trafficIndices.toArray(new String[trafficIndices.size()]));

            trafficDetailsList = parseTrafficDetailsFromESResult(elasticResult);
            entry.setDetailsList(trafficDetailsList);
        }

        return responseEntries;
    }

    private List<TrafficDetails> parseTrafficDetailsFromESResult(ElasticResult elasticResult) {
        if (elasticResult == null || CollectionUtils.isNullOrEmpty(elasticResult.getData())) {
            return null;
        }

        List<TrafficDetails> trafficDetailsList = new ArrayList<>();
        LinkedList<Map<String, Object>> dataList = elasticResult.getData();

        for (Map<String, Object> document : dataList) {
            try {
                String docString = objectMapper.writeValueAsString(document);
                TrafficDetails trafficDetails = objectMapper.readValue(docString, TrafficDetails.class);
                trafficDetailsList.add(trafficDetails);
            } catch (IOException e) {
                String errorMsg = "Error while serializing traffic details document : [" + document + "] read from ES.";
                log.error(errorMsg, e);
                throw new ServiceException(errorMsg, e);
            }
        }

        return trafficDetailsList;
    }

    public ElasticResult openPortMaxTSFromTraffic(String customerUUID, String assetUUID, String filterQuery, String startTs, String endTs, DestinationPort port) {
        List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID,startTs, endTs);
        // build and set filter
        String modifiedQuery = TrafficESUtils.buildSearchFilter(customerUUID, new ArrayList<String>(){{add(assetUUID);}}, filterQuery, startTs, endTs);

        modifiedQuery = translateOpenPortsIntoTraffic(modifiedQuery);
        modifiedQuery = modifiedQuery + " and serverPort :`" + port.getPort() + "`"
                        + " and protocol:`" + port.getProtocol() + "`"
                        + (!StringUtils.isEmpty(port.getService())? " and detectedService : `" + port.getService() + "`" : " and detectedService is null");
        modifiedQuery = replaceTrafficSummaryTokens(modifiedQuery);
        List<GroupByQuery> grpQueryList = new ArrayList<>();
        GroupByQuery query = new GroupByQuery();
      /*  query.setGroupByField("timestamp");
        query.setOperation("MAX");*/
        List<GroupByQuery.GroupByField> groupByQueryList = new ArrayList<>();
        GroupByQuery.GroupByField queryGField = new GroupByQuery.GroupByField();
        queryGField.setFieldName("timestamp");
        GroupByQuery.GroupOperation sum =  GroupByQuery.GroupOperation.MAX;
        queryGField.setGroupOperation(sum);
        groupByQueryList.add(queryGField);
        query.setGroupByFields(groupByQueryList);
        grpQueryList.add(query);


        ElasticSearchRequest esRequest = new ElasticSearchRequest();
        esRequest.setFilter(modifiedQuery);
        esRequest.setGroupByQueryList(grpQueryList);
        esRequest.setNeedNestedTotalCount(false);

        ElasticResult elasticResult = elasticSearchService.countQueryForDiffAggTypes(esRequest, Constants.TRAFFIC_ES_TYPE, trafficIndices.toArray(new String [trafficIndices.size()]));

        return elasticResult;
    }
}
