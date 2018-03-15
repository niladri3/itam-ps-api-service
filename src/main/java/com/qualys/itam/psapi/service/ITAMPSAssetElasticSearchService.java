package com.qualys.itam.psapi.service;

import com.qualys.itam.psapi.elasticsearch.exception.ITAMElasticSearchException;
import com.qualys.itam.psapi.elasticsearch.request.ElasticPaginationRequest;
import com.qualys.itam.psapi.elasticsearch.request.ElasticSearchRequest;
import com.qualys.itam.psapi.elasticsearch.response.ESAssetIdsSearchResult;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
//import com.qualys.itam.psapi.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.psapi.util.ITAMApiServiceErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Slf4j
public class ITAMPSAssetElasticSearchService {
    @Value("${elasticsearch.index.name}")
    private String esIndexName;

    @Value("${elasticsearch.index.type}")
    private String esIndexType;

    @Autowired
    ElasticSearchService elasticSearchService;

    public ElasticResult paginationSearch(String customerId, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ServiceException {

        try {

            ElasticPaginationRequest elasticPaginationRequest = new ElasticPaginationRequest();

            // Add customerId filter
            StringBuilder queryBuilder = new StringBuilder();
            // TODO : Validate inout dates.
            String scanDateRangeFilter = buildLastScanDateFilter(startDate, endDate);
            if (null != filterQuery) {
                queryBuilder.append("customerId: `" + customerId + "` AND (" + filterQuery + ")" + scanDateRangeFilter);
            } else {
                queryBuilder.append("customerId: `" + customerId + "`" + scanDateRangeFilter);
            }
            String modifiedFilterQuery = queryBuilder.toString();

            log.debug("Search filter to be sent to QQL : [{}]", modifiedFilterQuery);
            if (elasticSearchService.isValidQQLFilter(modifiedFilterQuery)) {
                elasticPaginationRequest.setFilter(modifiedFilterQuery);
            }

            // TODO : Validate sort param?
            if (sort == null || sort.isEmpty()) {
                // Note : Default sorting : last scanned dates for asset in descending order.
                sort = "[{\"activity.lastScanDate\":\"desc\"}]";
                log.debug("Using default sorting scheme while searching assets in ES : {}", sort);
            }

            elasticPaginationRequest.setPageNumber(pageNumber);
            elasticPaginationRequest.setPageSize(pageSize);
            elasticPaginationRequest.setSortParam(sort);

            return elasticSearchService.paginationSearch(elasticPaginationRequest, esIndexType, CollectionUtils.getArray(esIndexName));
        } /*catch (ElasticIndexException ie) {
            throw new ElasticsearchException(ElasticsearchErrorCode.ELASTIC_NODE_NOT_AVAILABLE_EXCEPTION, ie);
        } */ catch (Exception ex) {
            ServiceException se = new ServiceException(ITAMApiServiceErrorCode.FAILED_TO_EXECUTE_SEARCH_QUERY, ex);
            se.setMessageParams(ex.getMessage());
            throw se;
        }
    }

    private static String buildLastScanDateFilter(String startDate, String endDate) throws ValidationException {
        validateDate(startDate);
        validateDate(endDate);

        String scanDateRangeFilter = "";
        if (!StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            scanDateRangeFilter = " AND activity.lastScanDate: [" + Long.parseLong(startDate) + ".." + Long.parseLong(endDate) + "]";
        } else if (!StringUtils.isEmpty(startDate) && StringUtils.isEmpty(endDate)) {
            scanDateRangeFilter = " AND activity.lastScanDate >=" + Long.parseLong(startDate);
        } else if (StringUtils.isEmpty(startDate) && !StringUtils.isEmpty(endDate)) {
            scanDateRangeFilter = " AND activity.lastScanDate <=" + Long.parseLong(endDate);
        }
        return scanDateRangeFilter;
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

}
