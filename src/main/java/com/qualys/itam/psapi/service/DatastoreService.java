package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
//import com.qualys.itam.psapi.config.ITAMApiMonitoringConfig;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.elasticsearch.*;
import com.qualys.itam.psapi.response.*;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.AssetDetailsAllDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class DatastoreService {

    @Autowired
    private ITAMPSAssetElasticSearchService itamPSAssetElasticSearchService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${elasticsearch.index.name}")
    private String esIndexName;

    @Value("${elasticsearch.index.type}")
    private String esIndexType;

    // Get list of aset ids and total count from elastic search
    // Retrieve asset details and other details from cassandra
    // Build a result from the total count and read details.
    public ITAMPSAssetSearchResponse paginationSearch(String customerUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ValidationException, ITAMDatabaseException {
        ElasticResult elasticResult = itamPSAssetElasticSearchService.paginationSearch(customerUUID, filterQuery, pageNumber, pageSize, sort, startDate, endDate);

        ITAMPSAssetSearchResponse itamPSAssetSearchResponse = new ITAMPSAssetSearchResponse();
        itamPSAssetSearchResponse.setTotalCount(elasticResult.getTotalCount());
        log.info("Total no. of matching assets found in ES : {}", elasticResult.getTotalCount());

        LinkedList<ITAMPSAssetSearchResult> itamPSAssetSearchResultList = new LinkedList<ITAMPSAssetSearchResult>();

        for (Map<String, Object> esAssetResultMap: elasticResult.getData()) {
            //com.qualys.itam.api.model.elasticsearch.ITAMElasticSearchResult pojo = objectMapper.convertValue(esAssetResultMap, com.qualys.itam.api.model.elasticsearch.ITAMElasticSearchResult.class);
            ITAMPSAssetSearchResult pojo = objectMapper.convertValue(esAssetResultMap, ITAMPSAssetSearchResult.class);
            itamPSAssetSearchResultList.add(pojo);
        }

        if (itamPSAssetSearchResultList.size() > 0) {
            itamPSAssetSearchResponse.setItamPSAssetSearchResults(itamPSAssetSearchResultList);
        } else {
            log.debug("No matching assets found");
            itamPSAssetSearchResponse.setItamPSAssetSearchResults(new ArrayList<>());
        }

        return itamPSAssetSearchResponse;
    }


}
