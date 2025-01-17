package com.qualys.itam.psapi.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.response.ActiveAssetResponse;
import com.qualys.itam.psapi.response.DetectedServiceGrpByResponse;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.FamilyTotalBytesGrpByResponse;
import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.response.SourceDestinationAssetAggsResult;
import com.qualys.itam.psapi.response.TrafficDetailsEsResponse;
import com.qualys.itam.psapi.response.TrafficVolumeEsResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServerFinalResponse;
import com.qualys.itam.psapi.response.groupBy.GroupByServiceFinalResponse;
import com.qualys.itam.psapi.response.helper.GroupByFamily;
import com.qualys.itam.psapi.response.helper.GroupByServer;
import com.qualys.itam.psapi.response.helper.GroupByService;
import com.qualys.itam.psapi.util.Constants;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.metrics.cardinality.Cardinality;
import org.elasticsearch.search.aggregations.metrics.max.Max;
import org.elasticsearch.search.aggregations.metrics.min.Min;
import org.elasticsearch.search.aggregations.metrics.sum.Sum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by dkumar on 16/04/2020
 */

@Component
@Slf4j
public class ElasticSearchPasedResultProvider {

    @Autowired
    private ObjectMapper objectMapper;


    public ListAPIResponse parseListAPIResponse(SearchResponse response, String customerUUID) {
        ListAPIResponse result = new ListAPIResponse();
        if (response.getHits() == null || response.getHits().getTotalHits() == 0) {
            return result;
        }

        Map<String, Aggregation> aggregationMap = new HashMap<>();
        try {
            aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                String key = keyIterator.next();
                Aggregation aggregation = aggregationMap.get(key);
                if (aggregation instanceof Terms) {
                    Terms assetUUIDsFrom = (Terms) aggregation;
                    for (Terms.Bucket defaultGrpByBuckets : assetUUIDsFrom.getBuckets()) {
                        String defaultGroupByString = defaultGrpByBuckets.getKeyAsString();
                        String[] defaultgrpByArr = defaultGroupByString.split(Constants.HASH_STR, -1);
                        Map<String, Aggregation> aggMap = defaultGrpByBuckets.getAggregations().getAsMap();
                        Min FromDate = (Min) aggMap.get(Constants.FROM_DATE_STR);
                        Max toDate = (Max) aggMap.get(Constants.TO_DATE_STR);
                        Sum cts = (Sum) aggMap.get(Constants.CTS_STR);
                        Sum stc = (Sum) aggMap.get(Constants.STC_STR);
                        Sum txPkts = (Sum) aggMap.get(Constants.TXPKTS_STR);
                        Sum rxPkts = (Sum) aggMap.get(Constants.RXPKTS_STR);


                        SourceDestinationAssetAggsResult csResult = new SourceDestinationAssetAggsResult();
                        csResult.setMinTs(Double.valueOf(FromDate.getValue()).longValue());
                        csResult.setMaxTs(Double.valueOf(toDate.getValue()).longValue());
                        csResult.setCts(Double.valueOf(cts.getValueAsString()).longValue());
                        csResult.setStc(Double.valueOf(stc.getValueAsString()).longValue());
                        csResult.setTxPkts(Double.valueOf(txPkts.getValueAsString()).longValue());
                        csResult.setRxPkts(Double.valueOf(rxPkts.getValueAsString()).longValue());
                        if (defaultgrpByArr.length > 12) {
                            csResult.setAssetUUIDFrom(defaultgrpByArr[0]);
                            csResult.setSourceAssetName(defaultgrpByArr[1]);
                            csResult.setSourceIpAddress(defaultgrpByArr[2].equalsIgnoreCase("null") ? null : defaultgrpByArr[2]);
                            csResult.setSourceAssetStatus(defaultgrpByArr[3]);
                            csResult.setSourceHwCategory(defaultgrpByArr[4]);
                            csResult.setSourceOsCategory(defaultgrpByArr[5]);
                            String sourceLabels = defaultgrpByArr[6];
                            String sourceLabelsArr[] = sourceLabels.split(",");
                            if (sourceLabelsArr.length > 0) {
                                csResult.setSourceLabels(Arrays.asList(sourceLabelsArr));
                            }
                            csResult.setAssetUUIDTo(defaultgrpByArr[7]);
                            csResult.setDestinationAssetName(defaultgrpByArr[8]);
                            csResult.setDestinationIpAddress(defaultgrpByArr[9].equalsIgnoreCase("null") ? null : defaultgrpByArr[9]);
                            csResult.setDestinationAssetStatus(defaultgrpByArr[10]);
                            csResult.setDestinationHwCategory(defaultgrpByArr[11]);
                            csResult.setDestinationOsCategory(defaultgrpByArr[12]);
                            if (defaultgrpByArr.length > 13) {
                                String destinationLabels = defaultgrpByArr[13];
                                String destinationLabelsArr[] = destinationLabels.split(",");
                                if (destinationLabelsArr.length > 0) {
                                    csResult.setDestinationLabels(Arrays.asList(destinationLabelsArr));
                                }
                            }
                        } else {
                            csResult.setAssetUUIDFrom(defaultgrpByArr[0]);
                            csResult.setSourceAssetName(defaultgrpByArr[1]);
                            csResult.setSourceIpAddress(defaultgrpByArr[2]);
                            csResult.setSourceAssetStatus(defaultgrpByArr[3]);
                            csResult.setSourceHwCategory(defaultgrpByArr[4]);
                            csResult.setSourceOsCategory(defaultgrpByArr[5]);
                            csResult.setAssetUUIDTo(defaultgrpByArr[6]);
                            csResult.setDestinationAssetName(defaultgrpByArr[7]);
                            csResult.setDestinationIpAddress(defaultgrpByArr[8]);
                            csResult.setDestinationAssetStatus(defaultgrpByArr[9]);
                            csResult.setDestinationHwCategory(defaultgrpByArr[10]);
                            if (defaultgrpByArr.length > 11) {
                                csResult.setDestinationOsCategory(defaultgrpByArr[11]);
                            }

                        }

                        result.getTrafficFlows().add(csResult);
                    }

                }
            }


        } catch (Exception e) {
            log.error("Error occurred for customer [{}] while parsing the list api response, Error Message: [{}] : ", customerUUID, e.getMessage(), e);
        }

        return result;
    }


    public ElasticResult parseGroupByCountEsResponse(SearchResponse response, String customerUUID) {
        ElasticResult elasticResult = new ElasticResult();

        try {
            if (response.getHits() == null || response.getHits().getTotalHits() == 0) {
                return elasticResult;
            }

            Map<String, Aggregation> resultMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = resultMap.keySet().iterator();

            while (keyIterator.hasNext()) {
                String key = keyIterator.next();
                Terms termAggsBucket = (Terms) resultMap.get(key);
                if (termAggsBucket instanceof Terms) {
                    for (Terms.Bucket aggsBucket : termAggsBucket.getBuckets()) {
                        Map<String, Aggregation> cardinalityAggs = aggsBucket.getAggregations().getAsMap();
                        Cardinality cardinality = (Cardinality) cardinalityAggs.get(Constants.CARDINALITY_AGGS_STR);
                        elasticResult.getCount().put(aggsBucket.getKeyAsString(), cardinality.getValue());

                    }
                }
            }
        } catch (Exception e) {
            log.error("Error occurred for customer [{}] while parsing the GroupByCount response ", customerUUID, e);
        }

        return elasticResult;

    }

    public ElasticResult parseTotalUniqueAssetCountEsResponse(SearchResponse response, String customerUUID) {
        ElasticResult elasticResult = new ElasticResult();
        try {
            if (response.getHits() == null || response.getHits().getTotalHits() == 0) {
                return elasticResult;
            }
            Map<String, Aggregation> resultMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = resultMap.keySet().iterator();

            while (keyIterator.hasNext()) {

                String key = keyIterator.next();
                Terms termAggsBucket = (Terms) resultMap.get(key);

                if (termAggsBucket instanceof Terms) {
                    elasticResult.getCount().put(Constants.UNIQUE_ASSET_COUNT_STR, Long.valueOf(termAggsBucket.getBuckets().size()));
                }
            }

        } catch (Exception e) {
            log.error("Exception occurred for customer [{}] while parsing the ES response for total unique assets  ", customerUUID, e);
        }

        return elasticResult;
    }

    public ElasticResult parseTrafficDetailsEsResponse(SearchResponse response, String statusFlag, String customerUUID) {

        ElasticResult elasticResult = new ElasticResult();
        SearchHits searchHits = response.getHits();

        try {
            if (searchHits != null) {
                log.info("ES query returned successfully.");
                elasticResult.setScrollId(response.getScrollId());
                long totalCount = searchHits.getTotalHits();
                log.info("Total hits count : {}", totalCount);
                elasticResult.setTotalCount(totalCount);

                SearchHit[] searchHitArray = searchHits.getHits();
                if (searchHitArray != null) {
                    for (SearchHit searchHit : searchHitArray) {
                        String jsonStr = searchHit.getSourceAsString();
                        try {
                            if (statusFlag.equalsIgnoreCase(Constants.TRAFFIC_DETAILS_STR)) {
                                TrafficDetailsEsResponse trafficDetailsEsResponse = objectMapper.readValue(jsonStr, TrafficDetailsEsResponse.class);
                                elasticResult.getTrafficDetailsList().add(trafficDetailsEsResponse);

                            } else if (statusFlag.equalsIgnoreCase(Constants.TRAFFIC_VOLUME_STR)) {
                                TrafficVolumeEsResponse trafficVolumeEsResponse = objectMapper.readValue(jsonStr, TrafficVolumeEsResponse.class);
                                elasticResult.getTrafficVolumeList().add(trafficVolumeEsResponse);
                            }

                        } catch (Exception e) {
                            log.error("Exception occurred for customer [{}] while parsing the json string to object in parseTrafficDetailsEsResponse method for json str [{}] and exception ", customerUUID, jsonStr, e);
                        }
                    }

                }
            }

        } catch (Exception e) {
            log.error("Exception occurred for customer [{}] while parsing the ES response for traffic" + statusFlag + " is ", customerUUID, e);
        }

        return elasticResult;

    }


    public ElasticResult parseServiceFamilyTotalBytesGrpByESResponse(SearchResponse response, String customerUUID, String groupBy) {

        ElasticResult elasticResult = new ElasticResult();

        try {
            if (response.getHits() == null || response.getHits().getTotalHits() == 0) {
                return elasticResult;
            }

            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                String key = keyIterator.next();
                Terms termAggsBucket = (Terms) aggregationMap.get(key);
                if (termAggsBucket instanceof Terms) {
                    for (Terms.Bucket aggsBucket : termAggsBucket.getBuckets()) {
                        if (groupBy.equalsIgnoreCase(Constants.SERVICE_FAMILY_STR)) {
                            FamilyTotalBytesGrpByResponse familyRes = new FamilyTotalBytesGrpByResponse();
                            familyRes.setServiceFamily(aggsBucket.getKeyAsString());
                            familyRes.setCount(aggsBucket.getDocCount());
                            Map<String, Aggregation> totalBytAggs = aggsBucket.getAggregations().getAsMap();
                            Sum sum = (Sum) totalBytAggs.get(Constants.TOTAL_BYTES_STR);
                            familyRes.setTotalBytes(Double.valueOf(sum.getValue()).longValue());

                            elasticResult.getFamilyTotalBytesList().add(familyRes);
                        } else if (groupBy.equalsIgnoreCase(Constants.DETECTED_SERVICE_STR)) {
                            DetectedServiceGrpByResponse serviceGrpByResponse = new DetectedServiceGrpByResponse();
                            serviceGrpByResponse.setServiceName(aggsBucket.getKeyAsString());
                            serviceGrpByResponse.setCount(aggsBucket.getDocCount());
                            Map<String, Aggregation> totalBytAggs = aggsBucket.getAggregations().getAsMap();
                            Sum sum = (Sum) totalBytAggs.get(Constants.TOTAL_BYTES_STR);
                            serviceGrpByResponse.setTotalBytes(Double.valueOf(sum.getValue()).longValue());
                            elasticResult.getDetectedServiceGrpByResList().add(serviceGrpByResponse);
                        }
                    }

                }
            }

        } catch (Exception e) {
            log.error("Exception occurred for customer [{}] while parsing the ES response for grpByServiceFamily  ", customerUUID, e);
        }
        return elasticResult;
    }


    public ActiveAssetResponse parseActiveAssetESResponse(SearchResponse response, String customerUUID) {

        SearchHits searchHits = response.getHits();
        ActiveAssetResponse activeAssetResponse = new ActiveAssetResponse();
        try {
            if (searchHits != null) {
                SearchHit[] searchHitArray = searchHits.getHits();
                if (searchHitArray != null) {
                    for (SearchHit searchHit : searchHitArray) {
                        activeAssetResponse.setActiveAsset(searchHit.getId());
                        activeAssetResponse.setAssetFoundFlag(true);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Exception occurred for customer [{}] while parsing the ES response for activeAssets  ", customerUUID, e);
        }

        return activeAssetResponse;
    }


    public ElasticResult groupByResultEsResponse(SearchResponse response, String customerUUID, String groupBy) {

        ElasticResult elasticResult = new ElasticResult();
        List<GroupByServerFinalResponse> groupByServerFinalResponseList = new ArrayList<>();
        List<GroupByServiceFinalResponse> groupByServiceFinalResponsesList = new ArrayList<>();

        try {
            if (response.getHits() == null || response.getHits().getTotalHits() == 0) {
                return elasticResult;
            }

            Map<String, Aggregation> aggregationMap = response.getAggregations().getAsMap();
            Iterator<String> keyIterator = aggregationMap.keySet().iterator();
            while (keyIterator.hasNext()) {
                String key = keyIterator.next();
                Terms termsAggsBucket = (Terms) aggregationMap.get(key);
                if (termsAggsBucket instanceof Terms) {
                    for (Terms.Bucket aggsBucket : termsAggsBucket.getBuckets()) {

                        if (groupBy.equalsIgnoreCase(Constants.DETECTED_SERVICE_STR)) {
                            GroupByService groupByService = new GroupByService();
                            String defaultGroupByString = aggsBucket.getKeyAsString();
                            String[] defaultGrpByArr = defaultGroupByString.split(Constants.HASH_STR, -1);
                            Map<String, Aggregation> aggMap = aggsBucket.getAggregations().getAsMap();
                            Sum cts = (Sum) aggMap.get(Constants.RXBYTES_STR);
                            Sum stc = (Sum) aggMap.get(Constants.TXBYTES_STR);
                            Cardinality client = (Cardinality) aggMap.get(Constants.CLIENT_STR);
                            Cardinality server = (Cardinality) aggMap.get(Constants.SERVER_STR);

                            LinkedHashMap<String, Object> currGroupByEntryFields = new LinkedHashMap<>();

                            if (defaultGrpByArr != null) {
                                if (defaultGrpByArr.length > 0) {
                                    groupByService.setDetectedService(defaultGrpByArr[0]);
                                    groupByService.setServiceFamily(defaultGrpByArr[1]);
                                }
                            }
                            Long ctsV = 0L;
                            Long stcV = 0L;
                            ctsV = Double.valueOf(cts.getValue()).longValue();
                            stcV = Double.valueOf(stc.getValue()).longValue();
                            groupByService.setCts(ctsV);
                            groupByService.setStc(stcV);
                            groupByService.setTotal(ctsV + stcV);
                            groupByService.setClientCount(Double.valueOf(client.getValue()).longValue());
                            groupByService.setServerCount(Double.valueOf(server.getValue()).longValue());

                            elasticResult.getGroupByServiceFinalResponse().getGroupByServiceList().add(groupByService);

                        } else if (groupBy.equalsIgnoreCase(Constants.SERVICE_FAMILY_STR)) {
                            String serviceFamily = aggsBucket.getKeyAsString();
                            GroupByFamily groupByFamily = new GroupByFamily();
                            Map<String, Aggregation> aggMap = aggsBucket.getAggregations().getAsMap();
                            Sum cts = (Sum) aggMap.get(Constants.RXBYTES_STR);
                            Sum stc = (Sum) aggMap.get(Constants.TXBYTES_STR);

                            Cardinality client = (Cardinality) aggMap.get(Constants.CLIENT_STR);
                            Cardinality server = (Cardinality) aggMap.get(Constants.SERVER_STR);
                            LinkedHashMap<String, Object> currGroupByEntryFields = new LinkedHashMap<>();
                            groupByFamily.setServiceFamily(serviceFamily);
                            Long ctsVal = 0L;
                            Long stcVal = 0L;
                            ctsVal = Double.valueOf(cts.getValue()).longValue();
                            stcVal = Double.valueOf(stc.getValue()).longValue();
                            groupByFamily.setCts(ctsVal);
                            groupByFamily.setStc(stcVal);
                            groupByFamily.setTotal(ctsVal + stcVal);
                            groupByFamily.setClientCount(client.getValue());
                            groupByFamily.setServerCount(server.getValue());

                            elasticResult.getGroupByServiceFamilyFinalResponse().getGroupByFamilyList().add(groupByFamily);

                        } else if (groupBy.equalsIgnoreCase(Constants.SERVER_STR)) {
                            LinkedHashMap<String, Object> currGroupByEntryFields = new LinkedHashMap<>();
                            GroupByServer groupByServer = new GroupByServer();
                            String defaultGroupByString = aggsBucket.getKeyAsString();
                            String[] defaultGrpByArr = defaultGroupByString.split(Constants.HASH_STR, -1);
                            Map<String, Aggregation> aggMap = aggsBucket.getAggregations().getAsMap();
                            Sum cts = (Sum) aggMap.get(Constants.TXBYTES_STR);
                            Sum stc = (Sum) aggMap.get(Constants.RXPKTS_STR);
                            Sum stcPackets = (Sum) aggMap.get(Constants.RXPKTS_STR);
                            Sum ctsPackets = (Sum) aggMap.get(Constants.TXPKTS_STR);
                            Min fromDate = (Min) aggMap.get(Constants.FROM_DATE_STR);
                            Max toDate = (Max) aggMap.get(Constants.TO_DATE_STR);
                            //Terms ClientTermsAggsBucket = (Terms) aggMap.get(Constants.SOURCE_ASSET_STR+Constants.DOT_STR+Constants.ASSET_STATUS_STR);
                            Terms clientAssetStatusBucket = (Terms) aggMap.get(Constants.SOURCE_ASSET_STR + Constants.DOT_STR + Constants.ASSET_STATUS_STR);
                            //Cardinality server = (Cardinality) aggMap.get(Constants.SERVER_STR);
                            if (defaultGrpByArr != null) {
                                if (defaultGrpByArr.length > 0) {
                                    groupByServer.setServerAssetUUID(defaultGrpByArr[0]);
                                    groupByServer.setAssetName(defaultGrpByArr[1]);
                                    groupByServer.setIpAddress(defaultGrpByArr[2]);
                                    groupByServer.setAssetStatus(defaultGrpByArr[3]);
                                    groupByServer.setHwCategory(defaultGrpByArr[4]);
                                    if (defaultGrpByArr.length >= 5) {
                                        groupByServer.setOsCategory(defaultGrpByArr[5]);
                                    }
                                }
                            }

                            Long ctsVs = 0L;
                            Long stcVs = 0L;
                            ctsVs = Double.valueOf(cts.getValue()).longValue();//Double.valueOf(cts.getValue()).longValue();
                            stcVs = Double.valueOf(stc.getValue()).longValue();

                            groupByServer.setCts(ctsVs);
                            groupByServer.setStc(stcVs);
                            groupByServer.setTotalVolume(ctsVs + stcVs);
                            groupByServer.setCtsPackets(Double.valueOf(ctsPackets.getValue()).longValue());
                            groupByServer.setStcPackets(Double.valueOf(stcPackets.getValue()).longValue());
                            groupByServer.setStartTime(Double.valueOf(fromDate.getValue()).longValue());
                            groupByServer.setEndDate(Double.valueOf(toDate.getValue()).longValue());

                            for (Terms.Bucket assetStatus : clientAssetStatusBucket.getBuckets()) {
                                Map<String, Aggregation> clientAssetUUIDAggMap = assetStatus.getAggregations().getAsMap();
                                String bucketKey = assetStatus.getKeyAsString();
                                Terms stringTermsAssetUUID = (Terms) clientAssetUUIDAggMap.get("sourceAsset.assetUUID");
                                if (bucketKey.equalsIgnoreCase(Constants.INTERNAL_STR)) {
                                    groupByServer.setInternal(stringTermsAssetUUID.getBuckets().stream().count());

                                } else if (bucketKey.equalsIgnoreCase(Constants.EXTERNAL_STR)) {
                                    groupByServer.setExternal(stringTermsAssetUUID.getBuckets().stream().count());
                                }
                            }

                            elasticResult.getGroupByServerFinalResponse().getGroupByServerList().add(groupByServer);

                        } else if (groupBy.equalsIgnoreCase(Constants.CLIENT_STR)) {
                            /*LinkedHashMap<String, Object> currGroupByEntryFields = new LinkedHashMap<>();
                            String defaultGroupByString = aggsBucket.getKeyAsString();
                            String[] defaultGrpByArr = defaultGroupByString.split(Constants.HASH_STR, -1);
                            Map<String, Aggregation> aggMap = aggsBucket.getAggregations().getAsMap();
                            Sum cts = (Sum) aggMap.get(Constants.RXBYTES_STR);
                            Sum stc = (Sum) aggMap.get(Constants.TXBYTES_STR);
                            Cardinality client = (Cardinality) aggMap.get(Constants.CLIENT_STR);
                            Cardinality server = (Cardinality) aggMap.get(Constants.SERVER_STR);
                            if (defaultGrpByArr.length > 0) {
                                currGroupByEntryFields.put(Constants.CUSTOMER_UUID_STR, defaultGrpByArr[0]);
                                currGroupByEntryFields.put(Constants.ASSET_NAME_STR, defaultGrpByArr[1]);
                                currGroupByEntryFields.put(Constants.ASSET_STATUS_STR, defaultGrpByArr[3]);
                                currGroupByEntryFields.put(Constants.HW_CATEGORY_STR, defaultGrpByArr[4]);
                                if(defaultGrpByArr.length >= 5) {
                                    currGroupByEntryFields.put(Constants.OS_CATEGORY_STR, defaultGrpByArr[5]);
                                }
                            }

                            currGroupByEntryFields.put(Constants.CTS_STR, cts.getValue());
                            currGroupByEntryFields.put(Constants.STC_STR, stc.getValue());
                            currGroupByEntryFields.put(Constants.CLIENT_COUNT_STR, client.getValue());
                            currGroupByEntryFields.put(Constants.SERVER_COUNT_STR, server.getValue());*/

                        }
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error occurred while parsing the group by result for customer [{}] and group by is [{}] is  ", customerUUID, groupBy, e);
        }
        return elasticResult;
    }

}
