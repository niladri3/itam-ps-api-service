package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.itam.datastore.cassandra.provider.CustomerIndexProvider;
import com.qualys.itam.ps.datastore.provider.PSCustomerIndexProvider;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ESAssetIdsSearchResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticBiFieldGroupByResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.elasticsearch.util.ElasticSearchUtil;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.service.util.AssetESUtils;
import com.qualys.itam.psapi.util.APIUtils;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.psapi.util.ITAMApiServiceErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;


@Service
@Slf4j
public class ITAMAssetElasticSearchService {
    @Value("${elasticsearch.page.offset.multiplier:100}")
    private Integer pageOffsetMultiplier;

    @Value("${elasticsearch.index.type}")
    private String esIndexType;

    @Autowired
    private ElasticSearchConfig esConfig;

    @Autowired
    ElasticSearchService elasticSearchService;

    private static final String IS_VISIBLE_DELETED_INVENTORIED_FILTER_FOR_ASSETS = "(isVisible:`true` or isVisible is null) and (isDeleted:`false` or isDeleted is null) and (isInventory:`false` or isInventory is null)";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ElasticSearchUtil elasticSearchUtil;

    @Autowired
    private AssetESUtils assetESUtils;

    @Autowired
    private PSCustomerIndexProvider psCustomerIndexProvider;


    private static final Map<String, String> sortTokenMapForAsset =new HashMap<String, String>();
    static {
        sortTokenMapForAsset.put("asset", "asset.name"); // TODO: Do we need to specify as asset.fullName.keyword?
        sortTokenMapForAsset.put("operatingSystem", "operatingSystem.token1"); // TODO: Do we need to specify as operatingSystem.fullName.keyword?
        sortTokenMapForAsset.put("product", "hardware.token1"); // TODO: Do we need to specify as hardware.fullName.keyword?
        sortTokenMapForAsset.put("lastLoginInUser", "asset.lastLoggedOnUser");
        sortTokenMapForAsset.put("inventory", "inventory.lastUpdated");
    }

    private static final Map<String, String> sortTokenMapForAssetGroupBy =new HashMap<String, String>();
    static {
        sortTokenMapForAsset.put("accounts.username", "asset.accounts.name"); // TODO: Do we need to specify as asset.accounts.name.keyword?
    }

    public ElasticResult paginationSearch(String customerId, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ServiceException {

        try {

            ElasticPaginationRequest elasticPaginationRequest = new ElasticPaginationRequest();

            StringBuilder queryBuilder = new StringBuilder();

            // Filter only visible and no-deleted assets
            queryBuilder.append(IS_VISIBLE_DELETED_INVENTORIED_FILTER_FOR_ASSETS).append(" AND ");

            // TODO : Validate inout dates.
            String scanDateRangeFilter = buildLastUpdatedDateFilter(startDate, endDate);
            if (null != filterQuery) {
                queryBuilder.append("customerId: `" + customerId + "` AND (" + filterQuery + ")" + scanDateRangeFilter);
            } else {
                queryBuilder.append("customerId: `" + customerId + "`" + scanDateRangeFilter);
            }
            String modifiedFilterQuery = queryBuilder.toString();

            modifiedFilterQuery = elasticSearchService.replaceUserTokens(modifiedFilterQuery);
            log.debug("Search filter to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery)) {
                elasticPaginationRequest.setFilter(modifiedFilterQuery);
            }

            // TODO : Validate sort param?
            /*
            sort parameter looks like [{"activity":"asc"}] or [{"activity":"desc"}] for sorting by the right most column on activity
            if (sort.equals("activity")) {
                sort = "[{\"inventory.lastUpdated\":\"desc\"}]";
            }
            */
            if (sort == null || sort.isEmpty()) {
                // Note : Default sorting : last scanned dates for asset in descending order.
                //sort = "[{\"activity.lastScanDate\":\"desc\"}]";
                sort = "[{\"inventory.lastUpdated\":\"desc\"}]";
                log.debug("Using default sorting scheme while searching assets in ES : {}", sort);
            } else {
                    // Parse the sort param string and substitute the sort token sent from UI to those in the ES
                    ArrayList<Map<String, String>> translatedSortMapList = new ArrayList<Map<String, String>>();
                    try {
                        LinkedList<Map> list = objectMapper.readValue(sort, LinkedList.class);
                        if (list != null) {
                            for (Map sortMapTemp : list) {
                                LinkedHashMap<String, String> translatedSortMap = new LinkedHashMap<String, String>();
                                Iterator<Map.Entry> entryIterator = sortMapTemp.entrySet().iterator();
                                while (entryIterator.hasNext()) {
                                    Map.Entry entry = entryIterator.next();
                                    String key = entry.getKey().toString();
                                    Object value = entry.getValue();

                                    String translatedSortKey = key;
                                    if (sortTokenMapForAsset.get(key) != null) {
                                        translatedSortKey = sortTokenMapForAsset.get(key);
                                    }

                                    if (value instanceof String) {
                                        translatedSortMap.put(translatedSortKey, (String) value);
                                    } else {
                                        throw new Exception("This is an array of comma separated key:value JSON");
                                    }
                                }
                                translatedSortMapList.add(translatedSortMap);
                            }
                        }
                    } catch (Exception e) {
                        throw new org.elasticsearch.ElasticsearchException("Invalid Json string for sort" + e.getMessage());
                    }
                // Convert the sort map back to a string to pass to elasticPaginationRequest
                String translatedSortString = objectMapper.writeValueAsString(translatedSortMapList);
                sort = translatedSortString;
            }

            elasticPaginationRequest.setPageNumber(pageNumber);
            elasticPaginationRequest.setPageSize(pageSize);
            elasticPaginationRequest.setSortParam(sort);

            return elasticSearchService.paginationSearch(elasticPaginationRequest, esConfig.getEsPSAssetDocumentType(), esConfig.getEsPSAssetStaticIndexName(), CollectionUtils.getArray(esConfig.getEsPSAssetStaticIndexName()));
        } /*catch (ElasticIndexException ie) {
            throw new ElasticsearchException(ElasticsearchErrorCode.ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION, ie);
        } */ catch (Exception ex) {
            ServiceException se = new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_SEARCH_QUERY, ex);
            se.setMessageParams(ex.getMessage());
            throw se;
        }
    }


    public ESAssetIdsSearchResult paginationSearchForAssetIds(String customerUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ServiceException, ValidationException {

        try {

            ElasticPaginationRequest elasticPaginationRequest = new ElasticPaginationRequest();

            StringBuilder queryBuilder = new StringBuilder();
            // Filter only visible and no-deleted assets
            queryBuilder.append(IS_VISIBLE_DELETED_INVENTORIED_FILTER_FOR_ASSETS).append(" AND ");
            // TODO : Validate inout dates.
            String lastUpdatedDateFilter = buildLastUpdatedDateFilter(startDate, endDate);
            if (null != filterQuery) {
                queryBuilder.append("customerUUID: `" + customerUUID + "` AND (" + filterQuery + ")" + lastUpdatedDateFilter);
                //queryBuilder.append(filterQuery + " AND customerUUID: " + customerUUID + lastUpdatedDateFilter);
            } else {
                queryBuilder.append("customerUUID: `" + customerUUID + "`" + lastUpdatedDateFilter);
                //queryBuilder.append("customerUUID: " + customerUUID + lastUpdatedDateFilter);
            }
            String modifiedFilterQuery = queryBuilder.toString();
            modifiedFilterQuery = elasticSearchService.replaceUserTokens(modifiedFilterQuery);
            log.debug("Search filter to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery)) {
                elasticPaginationRequest.setFilter(modifiedFilterQuery);
            }

            // TODO : Validate sort param?
            if (sort == null || sort.isEmpty()) {
                // Note : Default sorting : last scanned dates for asset in descending order.
                sort = "[{\"inventory.lastUpdated\":\"desc\"}]";
                log.debug("Using default sorting scheme while searching assets in ES : {}", sort);
            } else {
                // Parse the sort param string and substitute the sort token sent from UI to those in the ES
                ArrayList<Map<String, String>> translatedSortMapList = new ArrayList<Map<String, String>>();
                try {
                    LinkedList<Map> list = objectMapper.readValue(sort, LinkedList.class);
                    if (list != null) {
                        for (Map sortMapTemp : list) {
                            LinkedHashMap<String, String> translatedSortMap = new LinkedHashMap<String, String>();
                            Iterator<Map.Entry> entryIterator = sortMapTemp.entrySet().iterator();
                            while (entryIterator.hasNext()) {
                                Map.Entry entry = entryIterator.next();
                                String key = entry.getKey().toString();
                                Object value = entry.getValue();

                                String translatedSortKey = key;
                                if (sortTokenMapForAsset.get(key) != null) {
                                    translatedSortKey = sortTokenMapForAsset.get(key);
                                }

                                if (value instanceof String) {
                                    translatedSortMap.put(translatedSortKey, (String) value);
                                } else {
                                    throw new Exception("This is an array of comma separated key:value JSON");
                                }
                            }
                            translatedSortMapList.add(translatedSortMap);
                        }
                    }
                } catch (Exception e) {
                    throw new org.elasticsearch.ElasticsearchException("Invalid Json string for sort" + e.getMessage());
                }
                // Convert the sort map back to a string to pass to elasticPaginationRequest
                String translatedSortString = objectMapper.writeValueAsString(translatedSortMapList);
                sort = translatedSortString;
            }

            elasticPaginationRequest.setPageNumber(pageNumber);
            elasticPaginationRequest.setPageSize(pageSize);
            elasticPaginationRequest.setSortParam(sort);

            String searchIndexName = assetESUtils.getIndexNameForCustomer(customerUUID);
            log.info("Searching for matching asset IDs in ES on type [{}] and index [{}]", esConfig.getEsPSAssetDocumentType(), CollectionUtils.getArray(searchIndexName));
            ESAssetIdsSearchResult esAssetIdsSearchResult = elasticSearchService.paginationSearchForIds(elasticPaginationRequest, esConfig.getEsPSAssetDocumentType(), esConfig.getEsPSAssetStaticIndexName(), CollectionUtils.getArray(searchIndexName));
            esAssetIdsSearchResult.setCustomerId(customerUUID);
            return esAssetIdsSearchResult;
        } /*catch (ElasticIndexException ie) {
            throw new ElasticsearchException(ElasticsearchErrorCode.ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION, ie);
        } */ catch (Exception ex) {
            ServiceException se = new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_SEARCH_QUERY, ex);
            se.setMessageParams(ex.getMessage());
            throw se;
        }
    }

    private static String buildLastUpdatedDateFilter(String startDate, String endDate) throws ValidationException {
        validateDate(startDate);
        validateDate(endDate);

        String formattedStartDate = "\"" + APIUtils.formatDateFromLong(startDate, Constants.ES_FIELD_DATE_PATTERN) + "\"";
        String formattedEndDate = "\"" + APIUtils.formatDateFromLong(endDate, Constants.ES_FIELD_DATE_PATTERN) + "\"";

        String inventoryLastUpdatedDateRangeFilter = "";
        if (!StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            inventoryLastUpdatedDateRangeFilter = " AND inventory.lastUpdated: [" + formattedStartDate + ".." + formattedEndDate + "]";
        } else if (!StringUtils.isEmpty(startDate) && StringUtils.isEmpty(endDate)) {
            inventoryLastUpdatedDateRangeFilter = " AND inventory.lastUpdated >=" + formattedStartDate;
        } else if (StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            inventoryLastUpdatedDateRangeFilter = " AND inventory.lastUpdated <=" + formattedEndDate;
        }
        return inventoryLastUpdatedDateRangeFilter;


    }

    private static void validateDate(String date) throws ValidationException {
        try {
            if (!StringUtils.isEmpty(date)) {
                Long.parseLong(date);
            }
        } catch (NumberFormatException e) {
            // TODO : Some validation exception or an error code for validation failures
            throw new ValidationException("Failed to validate date [" + date + "].", e);
        }
    }


    public ElasticResult countQuery(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String interval, String startDate, String endDate, boolean needNestedTotalCount, boolean needBucketCount, Long pageNumber, Long pageSize) throws ServiceException {
        ElasticResult elasticResult;
        try {
            String[] indices = CollectionUtils.getArray(assetESUtils.getIndexNameForCustomer(customerUUID));

            ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();
            // Add customerUUID filter
            StringBuilder queryBuilder = new StringBuilder();

            // Filter only visible and no-deleted assets
            queryBuilder.append(IS_VISIBLE_DELETED_INVENTORIED_FILTER_FOR_ASSETS).append(" AND ");
            String lastUpdatedDateFilter = buildLastUpdatedDateFilter(startDate, endDate);
            if (null != filterQuery) {
                queryBuilder.append("customerUUID: `" + customerUUID + "` AND (" + filterQuery + ")" + lastUpdatedDateFilter);
            } else {
                queryBuilder.append("customerUUID: `" + customerUUID + "`" + lastUpdatedDateFilter);
            }
            String modifiedFilterQuery = queryBuilder.toString();

            modifiedFilterQuery = elasticSearchService.replaceUserTokens(modifiedFilterQuery);
            log.debug("Search filter to be sent to QQL : [{}]", modifiedFilterQuery);

            if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery)) {
                elasticSearchRequest.setFilter(modifiedFilterQuery);
            }
            // TODO : Validate sort param?
            if (sort == null || sort.isEmpty()) {
                // Note : Default sorting for group by is on count
                sort = "[{\"count\":\"desc\"}]";
                log.debug("Using default sorting scheme : {}", sort);
            } else {
                // Parse the sort param string and substitute the sort token sent from UI to those in the ES
                ArrayList<Map<String, String>> translatedSortMapList = new ArrayList<Map<String, String>>();
                try {
                    LinkedList<Map> list = objectMapper.readValue(sort, LinkedList.class);
                    if (list != null) {
                        for (Map sortMapTemp : list) {
                            LinkedHashMap<String, String> translatedSortMap = new LinkedHashMap<String, String>();
                            Iterator<Map.Entry> entryIterator = sortMapTemp.entrySet().iterator();
                            while (entryIterator.hasNext()) {
                                Map.Entry entry = entryIterator.next();
                                String key = entry.getKey().toString();
                                Object value = entry.getValue();

                                String translatedSortKey = key;
                                if (sortTokenMapForAssetGroupBy.get(key) != null) {
                                    translatedSortKey = sortTokenMapForAssetGroupBy.get(key);
                                }

                                if (value instanceof String) {
                                    translatedSortMap.put(translatedSortKey, (String) value);
                                } else {
                                    throw new Exception("This is an array of comma separated key:value JSON");
                                }
                            }
                            translatedSortMapList.add(translatedSortMap);
                        }
                    }
                } catch (Exception e) {
                    throw new org.elasticsearch.ElasticsearchException("Invalid Json string for sort" + e.getMessage());
                }
                // Convert the sort map back to a string to pass to elasticPaginationRequest
                String translatedSortString = objectMapper.writeValueAsString(translatedSortMapList);
                sort = translatedSortString;
            }


            elasticSearchRequest.setGroupByList(groupByList);
            elasticSearchRequest.setLimit((pageSize <= 0 ? 100000 : pageSize * pageOffsetMultiplier));
            elasticSearchRequest.setSort(sort);
            elasticSearchRequest.setInterval(interval);
            elasticSearchRequest.setNeedNestedTotalCount(needNestedTotalCount);
            elasticSearchRequest.setBucketCountRequired(needBucketCount);

            log.debug("ElasticSearchRequest - {}", elasticSearchRequest);

            log.info("Counting matching artifacts in elasticsearch on type :[{}] and index :[{}]", esConfig.getEsPSAssetDocumentType(), indices);
            elasticResult = elasticSearchService.countQuery(elasticSearchRequest, esConfig.getEsPSAssetDocumentType(), esConfig.getEsPSAssetStaticIndexName(), indices);

            // if sorting on "count" or the "group by token", do pagination here, else defer pagination to much later
            LinkedHashMap<String, String> sortMap = null;
            if (sort != null) {
                sortMap = elasticSearchUtil.convertMultiJsonToMap(sort);
                if ( (sortMap.containsKey(Constants.COUNT)) || ((groupByList.size() > 0) && (sortMap.containsKey(groupByList.get(0)))) ) {
                    if (pageSize > 0 && pageSize.longValue() < elasticResult.getBucketCount()) {
                        elasticResult = getPaginatedResult(pageNumber, pageSize, elasticResult);
                    }
                }
            }
        } /*catch (ElasticIndexException ie) {
            throw new ElasticsearchException(ElasticsearchErrorCode.ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION, ie);
        } */ catch (Exception e) {
            ServiceException se = new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_COUNT_QUERY, e);
            se.setMessageParams(e.getMessage());
            throw se;
        }
        return elasticResult;
    }


    public ElasticResult getPaginatedResult(Long pageNumber, Long pageSize, ElasticResult elasticResult) {
        if (pageNumber.longValue() < 0)
            return elasticResult;

        //Filtering bucket keys based on the pagination parameters
        List<String> filteredKeys = new ArrayList<>(elasticResult.getCount().keySet().stream().skip(pageNumber * pageSize).limit((pageSize)).collect(Collectors.toList()));
        //Getting paginated count map based on filtered keys
        LinkedHashMap filteredMap = new LinkedHashMap<>(elasticResult.getCount());
        filteredMap.keySet().retainAll(filteredKeys);

        return ElasticResult.builder()
                .bucketCount(elasticResult.getBucketCount())
                .count(filteredMap)
                .totalCount(elasticResult.getTotalCount())
                .build();
    }


    public String readCustomerUUIDForId(String customerUUID) {
        ElasticResult elasticResult;
        try {

            ElasticPaginationRequest elasticSearchRequest = new ElasticPaginationRequest();
            // Add customerId filter
            StringBuilder queryBuilder = new StringBuilder();
            queryBuilder.append("asset.customerUUID: " + customerUUID);

            String modifiedFilterQuery = queryBuilder.toString();

            if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery))
                elasticSearchRequest.setFilter(modifiedFilterQuery);

            elasticSearchRequest.setPageSize(1);

            return elasticSearchService.readCustomerUUIDForCustId(elasticSearchRequest);
        } /*catch (ElasticIndexException ie) {
            throw new ElasticsearchException(ElasticsearchErrorCode.ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION, ie);
        } */ catch (Exception e) {
            ServiceException se = new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_COUNT_QUERY, e);
            se.setMessageParams(e.getMessage());
            throw se;
        }
    }

    public ElasticBiFieldGroupByResult subGrpByForOpenPorts(String customerUUID, String filter, List<String> groupByList, String sort, String startDate, String endDate, boolean needNested, String outerType, String innerType, Number limit, Long pageNumber, Long pageSize) throws ServiceException, ValidationException {
        ElasticSearchRequest elasticSearchRequest = new ElasticSearchRequest();

        String esIndexName = psCustomerIndexProvider.getCustomerIndexName(customerUUID);
        // Add customerId filter
        StringBuilder queryBuilder = new StringBuilder();
        // TODO : Validate inout dates.

        String lastUpdatedDateFilter = buildLastUpdatedDateFilter(startDate, endDate);
        if (null != filter) {
            queryBuilder.append("customerUUID: `" + customerUUID + "` AND (" + filter + ")" + lastUpdatedDateFilter);
        } else {
            queryBuilder.append("customerUUID: `" + customerUUID + "`" + lastUpdatedDateFilter);
        }

        String modifiedFilterQuery = queryBuilder.toString();
        modifiedFilterQuery = elasticSearchService.replaceUserTokens(modifiedFilterQuery);
        log.debug("Search filter to be sent to QQL : [{}]", modifiedFilterQuery);
        if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery)) {
            elasticSearchRequest.setFilter(modifiedFilterQuery);
        }

        // TODO : Validate sort param?
        if (sort == null || sort.isEmpty()) {
            // Note : Default sorting for group by is on count
            sort = "[{\"count\":\"desc\"}]";
            log.debug("Using default sorting scheme : {}", sort);
        } else {
            // Parse the sort param string and substitute the sort token sent from UI to those in the ES
            ArrayList<Map<String, String>> translatedSortMapList = new ArrayList<Map<String, String>>();
            try {
                LinkedList<Map> list = objectMapper.readValue(sort, LinkedList.class);
                if (list != null) {
                    for (Map sortMapTemp : list) {
                        LinkedHashMap<String, String> translatedSortMap = new LinkedHashMap<String, String>();
                        Iterator<Map.Entry> entryIterator = sortMapTemp.entrySet().iterator();
                        while (entryIterator.hasNext()) {
                            Map.Entry entry = entryIterator.next();
                            String key = entry.getKey().toString();
                            Object value = entry.getValue();

                            String translatedSortKey = key;
                            if (sortTokenMapForAssetGroupBy.get(key) != null) {
                                translatedSortKey = sortTokenMapForAssetGroupBy.get(key);
                            }

                            if (value instanceof String) {
                                translatedSortMap.put(translatedSortKey, (String) value);
                            } else {
                                throw new Exception("This is an array of comma separated key:value JSON");
                            }
                        }
                        translatedSortMapList.add(translatedSortMap);
                    }
                    // Convert the sort map back to a string to pass to elasticPaginationRequest
                    String translatedSortString = objectMapper.writeValueAsString(translatedSortMapList);
                    sort = translatedSortString;
                }
            } catch (Exception e) {
                throw new org.elasticsearch.ElasticsearchException("Invalid Json string for sort" + e.getMessage());
            }
        }

        elasticSearchRequest.setGroupByList(groupByList);
        elasticSearchRequest.setSort(sort);
        elasticSearchRequest.setNeedNestedTotalCount(needNested);
        elasticSearchRequest.setLimit(pageSize <= 0 ? 100000 : pageSize * esConfig.getPageOffsetMultiplier());

        log.debug("ElasticSearchRequest - {}", elasticSearchRequest);

        log.info("Grouping assets in ES on type [{}] and index [{}]", esIndexType, CollectionUtils.getArray(esIndexName));
        return elasticSearchService.countQueryWithSubAggsOpenPorts(elasticSearchRequest, filter, outerType, innerType, esIndexType, CollectionUtils.getArray(esIndexName));
    }



}
