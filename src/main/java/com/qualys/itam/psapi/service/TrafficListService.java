package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.psapi.dsservice.es.transformer.Transformer;
import com.qualys.itam.psapi.dsservice.es.transformer.TransformerFactory;
import com.qualys.itam.psapi.helper.TrafficListComparator;
import com.qualys.itam.psapi.provider.PaginationProvider;
import com.qualys.itam.psapi.response.ElasticResult;
import com.qualys.itam.psapi.response.ListAPIResponse;
import com.qualys.itam.psapi.response.tag.TagDetailsResponse;
import com.qualys.itam.psapi.util.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by shinge on 8/1/2019.
 */
@Service
@Slf4j
public class TrafficListService {


    @Autowired
    private ESServiceWrapper esServiceWrapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PaginationProvider paginationProvider;

    @Autowired
    TransformerFactory transformerFactory;

    @Autowired
    TagService tagService;

    public ListAPIResponse getTrafficDataForList(String customerUUID, String userUUID, String filter, int pageNumber, int pageSize, String sort, String startDate, String endDate) {
        ListAPIResponse resultList = new ListAPIResponse();

        if (sort == null) {
            sort = Constants.END_TIME_STR + Constants.COLON_STR + Constants.DESC;
        }

        String[] sortArr = sort.split(Constants.COLON_STR);
        ListAPIResponse trafficListRes = new ListAPIResponse();
        //Get customerID first for fetching tagID
        if (filter != null) {
            filter = getTagTokenModifiedFilter(customerUUID, filter);
        }

        try {
            trafficListRes = esServiceWrapper.getTrafficDataForList(customerUUID, userUUID, filter, pageNumber, pageSize, sort, startDate, endDate);
            if (null == trafficListRes || CollectionUtils.isEmpty(trafficListRes.getTrafficFlows())) {
                log.debug("Traffic data for list is null or empty for customerUuid: {}, filter: {}, sort: {}", customerUUID, filter, sort);
                return new ListAPIResponse();
            }

        } catch (Exception e) {
            log.error("Exception occurred while fetching the traffic data for list API for customerUuid: {}, filter: {}, sort: {}", customerUUID, filter, sort, e);
            throw e;
        }

        try {
            if (sort.contains(Constants.CLIENT_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                trafficListRes.getTrafficFlows().sort(new TrafficListComparator(sortArr[1].trim(), sortArr[0].trim()));
            } else if (sort.contains(Constants.SERVER_STR + Constants.DOT_STR + Constants.NAME_STR)) {
                trafficListRes.getTrafficFlows().sort(new TrafficListComparator(sortArr[1].trim(), sortArr[0].trim()));
            } else if (sort.contains(Constants.END_TIME_STR)) {
                trafficListRes.getTrafficFlows().sort(new TrafficListComparator(sortArr[1].trim(), sortArr[0].trim()));
            } else {
                trafficListRes.getTrafficFlows().sort(new TrafficListComparator(Constants.DESC, Constants.END_TIME_STR));
            }
            resultList = paginationProvider.getPaginatedResultForListAPI(trafficListRes, pageNumber, pageSize);

        } catch (Exception e) {
            log.error("Exception occurred while sorting the list data for customerUuid: {}, trafficList: {}", customerUUID, trafficListRes);
            log.error("Exception occurred while sorting the list data is  {}", e.getMessage(), e);
            //throw e;
        }

        return resultList;
    }

    private String replaceTagTokensInQryFilter(String filter, Map<String, String> hashMap) {
        for (Map.Entry<String, String> entry : hashMap.entrySet()) {
            filter = filter.replace(entry.getKey(), entry.getValue());
        }
        return filter;
    }


    private void prepareMapForTagTokenReplacement(Map<String, String> tagTokenHashMap, Map<String, Integer> tagNameIdMap, Map<String, String> finalTagTokenMap) {
        String pattern = "\"|'|`";
        for (Map.Entry<String, String> entry : tagTokenHashMap.entrySet()) {
            String key = entry.getKey();
            String tagVal = entry.getValue().replaceAll(pattern, "");
            String tempArr[] = tagVal.split(":");
            if (tempArr.length > 1) {
                String tagName = tempArr[1].trim();
                if (tagNameIdMap.containsKey(tagName)) {
                    int tagId = tagNameIdMap.get(tagName);
                    String mapValue = tagVal.replaceAll(tagName, String.valueOf(tagId));
                    String tempVal = mapValue.replace("name", "id");
                    finalTagTokenMap.put(key, tempVal);
                }
            }
        }
    }

    private void prepareTagNameIdMap(Map<String, Integer> tagNameIdMap, List<TagDetailsResponse> tagDetailsResponseList) {
        for (TagDetailsResponse tagDetailsResponse : tagDetailsResponseList) {
            tagNameIdMap.put(tagDetailsResponse.getName(), tagDetailsResponse.getId());
        }
    }


    private List<String> getTagNameList(String filter, Map<String, String> hashMap) {
        String pattern = "\"|'|`";
        String arr[] = filter.split("\\s+(?:(and)|(or)|(OR)|(AND))\\s+");
        List<String> list = new ArrayList<>();
        for (String ele : arr) {
            if (ele.contains("client.tags.name") || ele.contains("server.tags.name")) {
                hashMap.put(ele, ele);
                String tempArr[] = ele.split(":");
                if (tempArr.length > 1) {
                    String tempTagName = tempArr[1].trim();
                    String tagName = tempTagName.replaceAll(pattern, "");
                    list.add(tagName);
                }
            }
        }
        return list;
    }


    public ElasticResult getTotalUniqueAssetsInTrafficFlow(String customerUUID, String userUUID, String groupBy, String filter, String startDate, String endDate) {
        ElasticResult elasticResult = new ElasticResult();
        try {
            //Get customerID first for fetching tagID
            if (filter != null) {
                filter = getTagTokenModifiedFilter(customerUUID, filter);
            }
            String groupByToken = Constants.groupByMap.get(groupBy);
            elasticResult = esServiceWrapper.getTotalUniqueAssetsInTrafficFlow(customerUUID, userUUID, groupByToken, filter, startDate, endDate);

        } catch (Exception e) {
            log.error("Error occurred while getting total unique assets for customer : [{}], error message : [{}]", customerUUID, e.getMessage(), e);
        }


        return elasticResult;
    }

    private String getTagTokenModifiedFilter(String customerUUID, String filter) {
        if (filter != null) {
            if (filter.contains("client.tags.name") || filter.contains("server.tags.name")) {
                Integer customerId = tagService.getCustomerId(customerUUID);
                // fetch tagIDs from GRC passing the tagNames so that asset tagId can participate for filtering assets
                Map<String, String> tagTokenHashMap = new HashMap<>();
                List<String> tags = getTagNameList(filter, tagTokenHashMap);
                List<TagDetailsResponse> list = tagService.getTagDetails(tags, customerId);
                HashMap<String, Integer> tagNameIdMap = new HashMap<>();
                prepareTagNameIdMap(tagNameIdMap, list);
                Map<String, String> finalTagTokenMap = new HashMap<>();
                prepareMapForTagTokenReplacement(tagTokenHashMap, tagNameIdMap, finalTagTokenMap);
                filter = replaceTagTokensInQryFilter(filter, finalTagTokenMap);
                //filter = "client.tags.id: '7834231'";
            }
        }
        return filter;
    }

    public ElasticResult getGroupByCount(String customerUUID, String userUUID, String groupBy, String filter, String startDate, String endDate, Integer pageNumber, Integer pageSize) {

        ElasticResult elasticResult = new ElasticResult();
        List<Transformer> transformers = new ArrayList<>();
        try {
            String groupByToken = Constants.groupByMap.get(groupBy);
            if (groupByToken == null) {
                groupByToken = groupBy;
            }
            if (groupByToken != null) {
                if (transformerFactory.getGroupResultTransformer(groupByToken) != null) {
                    transformers.add((Transformer) transformerFactory.getGroupResultTransformer(groupByToken));
                }
            }

            //Get customerID first for fetching tagID
            if (filter != null) {
                filter = getTagTokenModifiedFilter(customerUUID, filter);
            }

            elasticResult = esServiceWrapper.getGroupByCount(customerUUID, userUUID, groupByToken, filter, startDate, endDate, pageNumber, pageSize);

            if (transformers != null && !transformers.isEmpty()) {
                for (Transformer<ElasticResult> tr : transformers) {
                    elasticResult = tr.transformResult(elasticResult);
                }
            }
        } catch (Exception e) {
            log.error("Error occurred while getting groupby[{}] count for customer [{}] and exception ", groupBy, customerUUID, e);
        }

        return elasticResult;

    }

    public ElasticResult getTrafficDetails(String customerUUID, String userUUID, String filter, String[] fieldToInclude, String sort,
                                           String startDate, String endDate, Integer pageNumber, Integer pageSize, String statusFlag) {

        ElasticResult elasticResult = new ElasticResult();
        try {

            //Get customerID first for fetching tagID
            if (filter != null) {
                filter = getTagTokenModifiedFilter(customerUUID, filter);
            }

            elasticResult = esServiceWrapper.getTrafficDetails(customerUUID, userUUID, filter, fieldToInclude, sort, startDate, endDate, pageNumber, pageSize, statusFlag);

        } catch (Exception e) {
            log.error("Exception occurred while fetching the asset details for customer [{}] and exception ", customerUUID, e);
        }

        return elasticResult;

    }

    public ElasticResult getServiceFamily(String customerUUID, String userUUID, String filter, String groupBy, String startDate, String endDate, Integer pageNumber, Integer pageSize) {

        ElasticResult elasticResult = new ElasticResult();
        try {
            //Get customerID first for fetching tagID
            if (filter != null) {
                filter = getTagTokenModifiedFilter(customerUUID, filter);
            }
            String groupByToken = Constants.groupByMap.get(groupBy);
            elasticResult = esServiceWrapper.getServiceFamily(customerUUID, userUUID, filter, groupByToken, startDate, endDate, pageNumber, pageSize);

        } catch (Exception e) {
            log.error("exception occurred while getting service family result for customer [{}] and error is ", customerUUID, e);
        }

        return elasticResult;
    }


    public ElasticResult getGroupByResult(String customerUUID, String userUUID, String filter, String groupByToken, String startDate, String endDate, Integer startPage, Integer pageLimit) {

        ElasticResult elasticResult = new ElasticResult();

        try {
            //Get customerID first for fetching tagID
            if (filter != null) {
                filter = getTagTokenModifiedFilter(customerUUID, filter);
            }
            String groupBy = Constants.groupByMap.get(groupByToken);
            elasticResult = esServiceWrapper.getGroupByResult(customerUUID, userUUID, filter, groupBy, startDate, endDate, startPage, pageLimit);
        } catch (Exception e) {
            log.error("Exception occurred while fetching the groupByResult for customer [{}] for groupBy [{}] is ", customerUUID, groupByToken, e);
        }
        return elasticResult;

    }


}
