package com.qualys.itam.psapi.service;

import com.codahale.metrics.Timer;
import com.fasterxml.jackson.databind.InjectableValues;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchAggregationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.service.AbstractElasticService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchAggregationService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.model.Cassandra.DestinationPort;
import com.qualys.itam.psapi.model.elasticsearch.TrafficDetailsV2;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.service.util.TrafficESUtilsV2;
import com.qualys.itam.psapi.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.index.query.QueryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Created by sbihade on 02/2020
 */
@Service
@Slf4j
public class ITAMPSTrafficESServiceV2 extends AbstractElasticService {

    @Autowired
    private ElasticSearchService elasticSearchService;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Value("${elasticsearch.traffic.static.index.name.v2:itam-traffic-static-idx}")
    private String esTrafficStaticIndexName;

    @Autowired
    private TrafficESUtilsV2 trafficESUtils;
    @Autowired
    private ObjectMapper objectMapper;

    private static final String[] SOURCE_FIELDS_TRAFFIC_VOLUME= {"rxBytes","txBytes","startTime"};
    private static final String[] SOURCE_FIELDS_TRAFFIC_TABLE= {"rxBytes","txBytes","startTime","destinationAsset.port","protocol",
            "destinationAsset.address","sourceAsset.address","destinationAsset.labels","sourceAsset.labels",
            "destinationAsset.assetStatus","sourceAsset.assetStatus"};

    @Autowired
    @Qualifier("ESMultiFieldAggs")
    ElasticSearchAggregationService esMultiFieldAggsService;

    public ElasticResult trafficVolume(String customerUUID, List<String> assetUUIDs, String filterQuery, String dateField, List<String> groupByList, String interval, String startTs, String endTs) {

        // Find the list of traffic indices.
        List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID,startTs, endTs);
        ElasticPaginationRequest esRequest = new ElasticPaginationRequest();

        // build and set filter
       // String modifiedQuery = TrafficESUtilsV2.buildSearchFilterTemp(customerUUID, assetUUIDs, filterQuery, startTs, endTs);
        QueryBuilder queryBuilders=TrafficESUtilsV2.buildNamedQuery(customerUUID,assetUUIDs,filterQuery, startTs, endTs);
        String modifiedQuery =this.replaceTrafficSummaryTokens(filterQuery);
//        modifiedQuery=TrafficESUtilsV2.removeTrafficTypeToken(modifiedQuery);
        modifiedQuery =  TrafficESUtilsV2.modifySearchFilter(assetUUIDs,modifiedQuery, startTs, endTs);
        modifiedQuery = this.manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setPageSize(Constants.ES_MAX_SEARCH_RECORDS_SIZE);
        // Set sort param
        esRequest.setSortParam(Constants.TRAFFIC_SORT_DESC);
        esRequest.setNeedNestedTotalCount(false);
        ElasticResult elasticResult = elasticSearchService.paginationSearch(esRequest, Constants.TRAFFIC_ES_TYPE_V2, esTrafficStaticIndexName,SOURCE_FIELDS_TRAFFIC_VOLUME,queryBuilders,trafficIndices.toArray(new String[trafficIndices.size()]));
        return elasticResult;
    }

    public ElasticResult countQueryForDiffAggTypes(String customerUUID, List<String> assetUUIDs, String filterQuery, List<GroupByQuery> groupByList, String startTs, String endTs) {
        List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID,startTs, endTs);
        ElasticSearchRequest esRequest = new ElasticSearchRequest();
        String modifiedQuery = replaceTrafficSummaryTokens(filterQuery);
        modifiedQuery = TrafficESUtilsV2.buildSearchFilter(customerUUID, assetUUIDs, modifiedQuery, startTs, endTs,"client");
        modifiedQuery = manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setGroupByQueryList(groupByList);
        esRequest.setNeedNestedTotalCount(false);

        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResultClient = elasticSearchService.countQueryForDiffAggTypes(esRequest, Constants.TRAFFIC_ES_TYPE_V2, trafficIndices.toArray(new String [trafficIndices.size()]));
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        modifiedQuery = replaceTrafficSummaryTokens(filterQuery);
        modifiedQuery = TrafficESUtilsV2.buildSearchFilter(customerUUID, assetUUIDs, modifiedQuery, startTs, endTs,"server");
        modifiedQuery = manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setGroupByQueryList(groupByList);
        esRequest.setNeedNestedTotalCount(false);
        long esProcessingStartTime1 = System.nanoTime();
        ElasticResult elasticResultServer = elasticSearchService.countQueryForDiffAggTypes(esRequest, Constants.TRAFFIC_ES_TYPE_V2, trafficIndices.toArray(new String [trafficIndices.size()]));
        long esProcessingTime1 = System.nanoTime() - esProcessingStartTime1;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime1);

        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        elasticResultClient =trafficESUtils.aggregatClientServerTraffic(elasticResultClient,elasticResultServer);

        log.info("Time taken to fetch total traffic from ES for CustomerUUID : " + customerUUID + " is : "  + esTimeElapsed + "ms.");
        return elasticResultClient;
    }


    public List<GenericGroupByIdResponseEntry> trafficTable(String customerUUID, List<String> assetUUIDs, String filterQuery, String startTs, String endTs) {

        // TODO : What if empty?
        List<String> trafficIndices = trafficESUtils.getIndexNamesForTSRange(customerUUID,startTs, endTs);
        ElasticSearchAggregationRequest esRequest = new ElasticSearchAggregationRequest();
        List<String> groupByTokenList = new ArrayList<String>() {{
            add("serviceFamily");
            add("detectedService");
            add("serverApplication");
        }};
        List<GroupByQuery> groupByQueryList=new ArrayList<>();
        GroupByQuery groupByQuery=new GroupByQuery();
       /* groupByQuery.setGroupByField("txBytes");
        groupByQuery.setGroupByFields();
        groupByQuery.setOperation(GroupBYOperation.SUM.toString());
        groupByQueryList.add(groupByQuery);
        groupByQuery=new GroupByQuery();
        groupByQuery.setGroupByField("rxBytes");
        groupByQuery.setOperation(GroupBYOperation.SUM.toString());*/

        List<GroupByQuery.GroupByField> groupByQueryFieldList = new ArrayList<>();

        GroupByQuery.GroupByField queryGField = new GroupByQuery.GroupByField();
        queryGField.setFieldName("txBytes");
        GroupByQuery.GroupOperation sum =  GroupByQuery.GroupOperation.SUM;
        queryGField.setGroupOperation(sum);

        GroupByQuery.GroupByField queryGField2 = new GroupByQuery.GroupByField();
        queryGField2.setFieldName("rxBytes");
        GroupByQuery.GroupOperation sum2 =  GroupByQuery.GroupOperation.SUM;
        queryGField2.setGroupOperation(sum2);

        groupByQueryFieldList.add(queryGField);
        groupByQueryFieldList.add(queryGField2);
        groupByQuery.setGroupByFields(groupByQueryFieldList);

        groupByQueryList.add(groupByQuery);
        esRequest.setGroupByQueryList(groupByQueryList);
        esRequest.setGroupByList(groupByTokenList);
        esRequest.setCustomAggregationBucket(new HashMap(){{
            put("trafficAs","Client");
        }});
        String modifiedQuery = replaceTrafficSummaryTokens(filterQuery);
        modifiedQuery = TrafficESUtilsV2.buildSearchFilter(customerUUID, assetUUIDs, modifiedQuery, startTs, endTs,"client");
        modifiedQuery = manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setNeedNestedTotalCount(false);
        List<GenericGroupByIdResponseEntry> responseEntryListClient = esMultiFieldAggsService.query(esRequest, Constants.TRAFFIC_ES_TYPE_V2, trafficIndices.toArray(new String[trafficIndices.size()]));
        responseEntryListClient = readExpandedRows(responseEntryListClient, customerUUID, assetUUIDs, modifiedQuery, startTs, endTs, trafficIndices,"client");
        //TODO: should create new request object?
        //TODO: call client and server query in parallel?
        modifiedQuery = replaceTrafficSummaryTokens(filterQuery);
        modifiedQuery = TrafficESUtilsV2.buildSearchFilter(customerUUID, assetUUIDs, modifiedQuery, startTs, endTs,"server");
        modifiedQuery = manipulateTrafficValues(modifiedQuery);
        esRequest.setFilter(modifiedQuery);
        esRequest.setCustomAggregationBucket(new HashMap(){{
            put("trafficAs","Server");
        }});
        esRequest.setCustomAggregationBucketMapping(new HashMap(){{
            put("rxBytes","txBytes");
            put("txBytes","rxBytes");
        }});
        List<GenericGroupByIdResponseEntry> responseEntryListServer = esMultiFieldAggsService.query(esRequest, Constants.TRAFFIC_ES_TYPE_V2, trafficIndices.toArray(new String[trafficIndices.size()]));
        responseEntryListServer = readExpandedRows(responseEntryListServer, customerUUID, assetUUIDs, modifiedQuery, startTs, endTs, trafficIndices,"server");
        List<GenericGroupByIdResponseEntry> responseEntryList=new ArrayList<>();

        if(responseEntryListClient!=null)responseEntryList.addAll(responseEntryListClient);
        if(responseEntryListServer!=null)responseEntryList.addAll(responseEntryListServer);
        return responseEntryList;
    }


    private List<GenericGroupByIdResponseEntry> readExpandedRows(List<GenericGroupByIdResponseEntry> responseEntries, String customerUUID, List<String> assetUUIDs, String filterQuery,
                                                                 String startTs, String endTs, List<String> trafficIndices,String trafficType) {
        if (CollectionUtils.isNullOrEmpty(responseEntries)) {
            return responseEntries;
        }

        for (GenericGroupByIdResponseEntry entry : responseEntries) {
            LinkedHashMap<String, String> fieldsMap = (LinkedHashMap)entry.getFields();
            List<TrafficDetailsV2> trafficDetailsList = new ArrayList<>();
            // TODO : To use input query
            String query = TrafficESUtilsV2.buildSummaryTableExpandedRowsQuery(filterQuery, customerUUID,
                    assetUUIDs,
                    fieldsMap.get("serverApplication"),
                    fieldsMap.get("serviceFamily"),
                    fieldsMap.get("detectedService"),
                    startTs,
                    endTs);

            ElasticPaginationRequest esRequest = new ElasticPaginationRequest();
            esRequest.setFilter(query);
            esRequest.setSortParam(Constants.TRAFFIC_SORT_DESC);
            // TODO : Note : Reads 10K records. This number also looks big considering UI.
            esRequest.setPageNumber(0);
            esRequest.setPageSize(10000);
            //TODO take care of nulls being passed.
            ElasticResult elasticResult = elasticSearchService.paginationSearch(esRequest, Constants.TRAFFIC_ES_TYPE_V2, esTrafficStaticIndexName, SOURCE_FIELDS_TRAFFIC_TABLE,null,trafficIndices.toArray(new String[trafficIndices.size()]));

            trafficDetailsList = parseTrafficDetailsFromESResult(elasticResult,trafficType);
            entry.setDetailsList(trafficDetailsList);
        }

        return responseEntries;
    }

    private List<TrafficDetailsV2> parseTrafficDetailsFromESResult(ElasticResult elasticResult,String trafficType) {
        if (elasticResult == null || CollectionUtils.isNullOrEmpty(elasticResult.getData())) {
            return null;
        }

        List<TrafficDetailsV2> trafficDetailsList = new ArrayList<>();
        LinkedList<Map<String, Object>> dataList = elasticResult.getData();

        for (Map<String, Object> document : dataList) {
            try {
                String docString = objectMapper.writeValueAsString(document);
                objectMapper.registerModule(new SimpleModule(){

                });
                TrafficDetailsV2 trafficDetails = objectMapper.setInjectableValues(new InjectableValues.Std().addValue("traffic.type",trafficType)).readValue(docString, TrafficDetailsV2.class);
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
        String modifiedQuery = replaceTrafficSummaryTokens(filterQuery);
        modifiedQuery = TrafficESUtilsV2.buildSearchFilter(customerUUID, new ArrayList<String>(){{add(assetUUID);}}, modifiedQuery, startTs, endTs,"server");

        modifiedQuery = translateOpenPortsIntoTraffic(modifiedQuery);
        modifiedQuery = modifiedQuery + " and destinationAsset.port :`" + port.getPort() + "`"
                        + " and protocol:`" + port.getProtocol() + "`"
                        + (!StringUtils.isEmpty(port.getService())? " and detectedService : `" + port.getService() + "`" : " and detectedService is null");
        List<GroupByQuery> grpQueryList = new ArrayList<>();
        GroupByQuery query = new GroupByQuery();
        /*query.setGroupByField("startTime");
        query.setOperation("MAX");*/
        List<GroupByQuery.GroupByField> groupByQueryList = new ArrayList<>();
        GroupByQuery.GroupByField queryGField = new GroupByQuery.GroupByField();
        queryGField.setFieldName("startTime");
        GroupByQuery.GroupOperation sum =  GroupByQuery.GroupOperation.MAX;
        queryGField.setGroupOperation(sum);
        groupByQueryList.add(queryGField);
        query.setGroupByFields(groupByQueryList);


        grpQueryList.add(query);


        ElasticSearchRequest esRequest = new ElasticSearchRequest();
        esRequest.setFilter(modifiedQuery);
        esRequest.setGroupByQueryList(grpQueryList);
        esRequest.setNeedNestedTotalCount(false);

        ElasticResult elasticResult = elasticSearchService.countQueryForDiffAggTypes(esRequest, Constants.TRAFFIC_ES_TYPE_V2, trafficIndices.toArray(new String [trafficIndices.size()]));

        return elasticResult;
    }

    @Override
    public String replaceTrafficSummaryTokens(String query) {
        String updatedQuery = query;

        if (!StringUtils.isEmpty(updatedQuery)) {
            for (Map.Entry<String, String> tokenMapping : Constants.trafficSummaryTokensV2.entrySet()) {
                updatedQuery = updatedQuery.replaceAll(tokenMapping.getKey() + "\\s*:(?!\\s*\\()", tokenMapping.getValue() + ":")
                        .replaceAll(tokenMapping.getKey() + " \\s*is null\\s*", tokenMapping.getValue() + " is null ")
                        .replaceAll(tokenMapping.getKey() + "\\s*[<(!=)]\\s*", tokenMapping.getValue() + " <")
                        .replaceAll(tokenMapping.getKey() + "\\s*[>(!=)]\\s*", tokenMapping.getValue() + " >");
            }
        }
        return updatedQuery;
    }
}
