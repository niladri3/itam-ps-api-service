package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
//import com.qualys.itam.psapi.config.ITAMApiMonitoringConfig;
import com.qualys.itam.cache.caches.CatalogArtifactCache;
import com.qualys.itam.cache.exception.ITAMCacheException;
import com.qualys.itam.psapi.cassandra.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.elasticsearch.response.ElasticResult;
import com.qualys.itam.psapi.elasticsearch.response.SubGroupByResponseEntry;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.Cassandra.*;
import com.qualys.itam.psapi.model.elasticsearch.*;
import com.qualys.itam.psapi.response.*;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.SchemaConstants;
import com.qualys.itam.schema.dto.catalog.*;
import com.qualys.itam.schema.dto.psa.AssetStringAttribute;
import com.qualys.itam.schema.dto.psa.Confidence;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
//import com.qualys.itam.schema.dto.psa.PSTraffic;
import com.qualys.itam.schema.dto.udt.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.*;

@Service
@Slf4j
public class DatastoreService {

    @Autowired
    private ITAMAssetElasticSearchService itamAssetElasticSearchService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CatalogArtifactCache catalogArtifactCache;

    @Autowired
    private ITAMAssetCassandraService itamPSAssetCassandraService;


    @Value("${elasticsearch.index.name}")
    private String esIndexName;

    @Value("${elasticsearch.index.type}")
    private String esIndexType;

    // Get list of aset ids and total count from elastic search
    // Retrieve asset details and other details from cassandra
    // Build a result from the total count and read details.
    public ITAMPSAssetSearchResponse paginationSearch(String customerUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ValidationException, ITAMDatabaseException {
        ElasticResult elasticResult = itamAssetElasticSearchService.paginationSearch(customerUUID, filterQuery, pageNumber, pageSize, sort, startDate, endDate);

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


    public Map<String, Long> countQuery(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String interval, String startDate, String endDate) throws ServiceException {
        log.info("Processing count request for passive scan assets.");
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, sort, interval, startDate, endDate, false);

        LinkedHashMap<String, Long> buckets = (LinkedHashMap<String, Long>) elasticResult.getCount();

        if (buckets.containsKey(Constants.NA_ARTIFACT_VALUE)) {
            long naCount = buckets.remove(Constants.NA_ARTIFACT_VALUE);
            buckets.put(Constants.EMPTY_ARTIFACT_VALUE, naCount);
        }

        elasticResult.setCount(buckets);

        return elasticResult.getCount();
    }


    private ITAMGrpByResponse formattedCountQuery(String customerUUID, String groupByToken, String filterQuery, Number limit, String startDate, String endDate) throws ServiceException {
        List<String> groupByList = new ArrayList<>();
        groupByList.add(groupByToken);

        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> aggrFieldWithCountMap = elasticResult.getCount();
        for (Map.Entry<String, Long> entry : aggrFieldWithCountMap.entrySet()) {
            LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
            currGroupByEntryFields.put(groupByToken, checkAndHandleNA(entry.getKey()));
            long currGroupByEntryCount = entry.getValue();
            GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
            currRespEntry.setCount(currGroupByEntryCount);
            currRespEntry.setFields(currGroupByEntryFields);
            groupByIdResponseList.add(currRespEntry);
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByAssetInfo(String customerUUID, String groupByToken, String filterQuery, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        /*
        operatingSystem.name => groupByOSName
        operatingSystem.edition => groupByOSEdition
        operatingSystem.marketVersion => groupByOSMarketVersion
        operatingSystem.version => groupByOSVersion

        hardware.product => groupByHWProduct
        hardware.model => groupByHWModel

        All other group by tokens => call countQuery and format the results to the desired format
         */
        List<String> groupBy = new ArrayList<>();
        ITAMGrpByResponse itamGrpByResponse = null;
        if (groupByToken.equals("operatingSystem.name")) {
            groupBy.add("operatingSystem.productId");
            itamGrpByResponse = groupByOsName(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else if (groupByToken.equals("operatingSystem.edition")) {
            groupBy.add("operatingSystem.editionId");
            itamGrpByResponse = groupByOsEdition(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else if (groupByToken.equals("operatingSystem.marketVersion")) {
            groupBy.add("operatingSystem.marketVersionId");
            itamGrpByResponse = groupByOsMarketVersion(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else if (groupByToken.equals("operatingSystem.version")) {
            groupBy.add("operatingSystem.versionId");
            itamGrpByResponse = groupByOsVersion(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else if (groupByToken.equals("hardware.product")) {
            groupBy.add("hardware.productId");
            itamGrpByResponse = groupByHwProduct(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else if (groupByToken.equals("hardware.model")) {
            groupBy.add("hardware.modelId");
            itamGrpByResponse = groupByHwModel(customerUUID, filterQuery, groupBy, limit, startDate, endDate);
        } else {
            itamGrpByResponse = formattedCountQuery(customerUUID, groupByToken, filterQuery, limit, startDate, endDate);
        }
        return itamGrpByResponse;
    }


    private LinkedHashMap<String, String> buildUnknownFields(String... fieldNames) {

        LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();

        if (fieldNames.length == 0) {
            return currGroupByEntryFields;
        }
        for (String fieldName : fieldNames) {
            currGroupByEntryFields.put(fieldName, Constants.UNKNOWN_ARTIFACT_VALUE);
        }
        return currGroupByEntryFields;
    }

    public ITAMGrpByResponse groupByOsName(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        //String customerId = itamAssetElasticSearchService.readCustomerUUIDForId(customerUUID);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped os.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "operatingSystem.category",
                "operatingSystem.publisher",
                "operatingSystem.name",
                "operatingSystem.marketVersion");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }
        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWProduct osProductResult = null;
            try {
                osProductResult = (SWProduct) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                log.error("Error while reading OS product details from catalog cache.");
                throw e;
            }
            if (osProductResult != null) {

                // From osProductResult, we want to extract Category name, Publisher name and OS Product name and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();

                String category = "n/a";
                if (osProductResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(osProductResult.getTaxonomy().getCategory());
                }
                String publisher = "n/a";
                if (osProductResult.getManufacturer() != null) {
                    publisher = checkAndHandleNA(osProductResult.getManufacturer().getName());
                }
                String osName = checkAndHandleNA(osProductResult.getName());

                currGroupByEntryFields.put("operatingSystem.category", category);
                currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                currGroupByEntryFields.put("operatingSystem.name", osName);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    private GenericGroupByIdResponseEntry buildUnknownGroupByEntry(Map<String, Long> idFieldWithCountMap, String ... fieldNames) {
        GenericGroupByIdResponseEntry unknownResponseEntry = null;
        if (idFieldWithCountMap.containsKey(SchemaConstants.UNKNOWN_ID)) {
            unknownResponseEntry = new GenericGroupByIdResponseEntry();
            LinkedHashMap<String, String> currGroupByEntryFields = buildUnknownFields(fieldNames);

            unknownResponseEntry.setFields(currGroupByEntryFields);
            unknownResponseEntry.setCount(idFieldWithCountMap.get(Constants.UNKNOWN_ID));
            idFieldWithCountMap.remove(Constants.UNKNOWN_ID);
        }
        return unknownResponseEntry;
    }


    public ITAMGrpByResponse groupByOsMarketVersion(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped os.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "operatingSystem.category",
                "operatingSystem.publisher",
                "operatingSystem.name",
                "operatingSystem.marketVersion");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWMktVersion osMarketVerionResult = null;
            try {
                osMarketVerionResult = (SWMktVersion) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                log.error("Error while reading OS market version details from catalog cache.");
                throw e;
            }
            if (osMarketVerionResult != null) {

                // From osMarketVerionResult, we want to extract Category name, Publisher name, OS Product name and OS Market Version and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                String category = "n/a";
                if (osMarketVerionResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(osMarketVerionResult.getTaxonomy().getCategory());
                }
                String publisher = "n/a";
                if (osMarketVerionResult.getManufacturer() != null) {
                    publisher = checkAndHandleNA(osMarketVerionResult.getManufacturer().getName());
                }
                String osName = "n/a";
                if (osMarketVerionResult.getProduct() != null) {
                    osName = checkAndHandleNA(osMarketVerionResult.getProduct().getName());
                }
                String osMarketVersion = checkAndHandleNA(osMarketVerionResult.getName());
                currGroupByEntryFields.put("operatingSystem.category", category);
                currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                currGroupByEntryFields.put("operatingSystem.name", osName);
                currGroupByEntryFields.put("operatingSystem.marketVersion", osMarketVersion);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    public ITAMGrpByResponse groupByOsVersion(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped os.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "operatingSystem.category",
                "operatingSystem.publisher",
                "operatingSystem.name",
                "operatingSystem.marketVersion",
                "operatingSystem.version");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWVersion osVersionResult = null;
            try {
                osVersionResult = (SWVersion) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                log.error("Error while reading OS version details from catalog cache.");
                throw e;
            }
            if (osVersionResult != null) {

                // From osVerionResult, we want to extract Category name, Publisher name, OS Product name, OS Market Version and OS Version and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                String category = "n/a";
                if (osVersionResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(osVersionResult.getTaxonomy().getCategory());
                }
                String publisher = "n/a";
                if (osVersionResult.getManufacturer() != null) {
                    publisher = checkAndHandleNA(osVersionResult.getManufacturer().getName());
                }
                String osName = "n/a";
                if (osVersionResult.getProduct() != null) {
                    osName = checkAndHandleNA(osVersionResult.getProduct().getName());
                }
                String osMarketVersion = "n/a";
                if (osVersionResult.getSwMktVersion() != null) {
                    osMarketVersion = checkAndHandleNA(osVersionResult.getSwMktVersion().getName());
                }

                String osVersion = checkAndHandleNA(osVersionResult.getName());
                currGroupByEntryFields.put("operatingSystem.category", category);
                currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                currGroupByEntryFields.put("operatingSystem.name", osName);
                currGroupByEntryFields.put("operatingSystem.marketVersion", osMarketVersion);
                currGroupByEntryFields.put("operatingSystem.version", osVersion);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    public ITAMGrpByResponse groupByOsEdition(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped os.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "operatingSystem.category",
                "operatingSystem.publisher",
                "operatingSystem.name",
                "operatingSystem.edition");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWEdition osEditionResult = null;
            try {
                osEditionResult = (SWEdition) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                log.error(" Error while reading OS edition details from catalog cache.");
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                throw e;
            }
            if (osEditionResult != null) {

                // From osEditionResult, we want to extract Category name, Publisher name, OS Product name and Edition and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                String category = "n/a";
                if (osEditionResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(osEditionResult.getTaxonomy().getCategory());
                }
                String publisher = "n/a";
                if (osEditionResult.getManufacturer() != null) {
                    publisher = checkAndHandleNA(osEditionResult.getManufacturer().getName());
                }
                String osName = "n/a";
                if (osEditionResult.getProduct() != null) {
                    osName = checkAndHandleNA(osEditionResult.getProduct().getName());
                }
                String osEdition = checkAndHandleNA(osEditionResult.getName());
                currGroupByEntryFields.put("operatingSystem.category", category);
                currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                currGroupByEntryFields.put("operatingSystem.name", osName);
                currGroupByEntryFields.put("operatingSystem.edition", osEdition);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByHwProduct(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped hw.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "hardware.category",
                "hardware.manufacturer",
                "hardware.product");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            HWProduct hwProductResult = null;
            try {
                hwProductResult = (HWProduct) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                log.error(" Error while reading hardware product details from catalog cache.");
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                throw e;
            }
            if (hwProductResult != null) {

                // From hwProductResult, we want to extract Category name, manufacturer and HW Product name and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                String category = "n/a";
                if (hwProductResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(hwProductResult.getTaxonomy().getCategory());
                }
                String manufacturer = "n/a";
                if (hwProductResult.getManufacturer() != null) {
                    manufacturer = checkAndHandleNA(hwProductResult.getManufacturer().getName());
                }
                String hwProductName = "n/a";
                if (hwProductResult.getName() != null) {
                    hwProductName = checkAndHandleNA(hwProductResult.getName());
                }
                currGroupByEntryFields.put("hardware.category", category);
                currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                currGroupByEntryFields.put("hardware.product", hwProductName);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByHwModel(String customerUUID, String filterQuery, List<String> groupByList, Number limit, String startDate, String endDate) throws ServiceException, ITAMCacheException, IOException {
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, filterQuery, groupByList, limit, null, null, startDate, endDate, false);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        // Handle unmapped hw.
        GenericGroupByIdResponseEntry unknownResponseEntry = buildUnknownGroupByEntry(idFieldWithCountMap, "hardware.category",
                "hardware.manufacturer",
                "hardware.product",
                "hardware.model");
        if (unknownResponseEntry != null) {
            groupByIdResponseList.add(unknownResponseEntry);
        }

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            HWModel hwModelResult = null;
            try {

                hwModelResult = (HWModel) catalogArtifactCache.get(entry.getKey());
            } catch (ITAMCacheException e) {
                log.error(" Error while reading hardware model details from catalog cache.");
                //monitoringConfig.getRedisReadExceptionMeter().mark();
                throw e;
            }
            if (hwModelResult != null) {

                // From hwModelResult, we want to extract Category name, manufacturer, HW Product name and model and along with that append entry.getValue()
                LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                String category = "n/a";
                if (hwModelResult.getTaxonomy() != null) {
                    category = checkAndHandleNA(hwModelResult.getTaxonomy().getCategory());
                }
                String manufacturer = "n/a";
                if (hwModelResult.getManufacturer() != null) {
                    manufacturer = checkAndHandleNA(hwModelResult.getManufacturer().getName());
                }
                String hwProductName = "n/a";
                if (hwModelResult.getHwproduct() != null) {
                    hwProductName = checkAndHandleNA(hwModelResult.getHwproduct().getName());
                }
                String hwModel = checkAndHandleNA(hwModelResult.getName());
                currGroupByEntryFields.put("hardware.category", category);
                currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                currGroupByEntryFields.put("hardware.product", hwProductName);
                currGroupByEntryFields.put("hardware.model", hwModel);
                long currGroupByEntryCount = entry.getValue();
                GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
                currRespEntry.setCount(currGroupByEntryCount);
                currRespEntry.setFields(currGroupByEntryFields);
                groupByIdResponseList.add(currRespEntry);
            }
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    private String checkAndHandleNA(String value) {

        if (Constants.NA_ARTIFACT_VALUE.equals(value)) {
            value = Constants.EMPTY_ARTIFACT_VALUE;
        }
        return value;
    }


    /**
     * TODO : Handled Undefined, Unknown and NA
     * @param customerUUID
     * @param filter
     * @param groupByTokens
     * @param needNested
     * @param limit
     * @returnß
     */
    public List<SubGroupByResponseEntry> subGrpBy(String customerUUID, String filter, List<String> groupByTokens, boolean needNested, Number limit) {
        List<SubGroupByResponseEntry> subGroupByResults = itamAssetElasticSearchService.subGrpBy(customerUUID, filter, groupByTokens, needNested, limit);
        log.debug("subGroupByResults - {}", subGroupByResults);
        return subGroupByResults;
    }



    // Retrieve asset details summary from cassandra
    public ITAMPSAssetDetailsAssetSummary getITAMPSAssetDetailsAssetSummary(String customerUUID, String leId, String leAssetId) throws ITAMDatabaseException {

        ITAMPSAssetDetailsAssetSummary itampsAssetDetailAssetSummary = new ITAMPSAssetDetailsAssetSummary();

        log.info("Fetching asset details from cassandra.");
        // TODO: Get customerId from customerUUID
        //Long customerId = Long.parseLong(customerUUID);
        PSAssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsAssetSummary(customerUUID, leAssetId);

        if (psAssetDetails == null) {
            log.info("No PS asset details fetched from cassandra.");
        } else {
            // populate the header section of Asset Summary
            AssetSummaryHeaderSection headerSection = new AssetSummaryHeaderSection();
            Asset psAsset = psAssetDetails.getAsset();
            if (psAsset != null) {
                if (psAsset.getName() != null) {
                    headerSection.setHostName(psAssetDetails.getAsset().getName());
                } else {
                    headerSection.setHostName(psAssetDetails.getAsset().getAddress());
                }
            }
            PSOperatingSystem psOperatingSystem = psAssetDetails.getOperatingSystem();
            if (psOperatingSystem != null) {
                headerSection.setOsFullName(psOperatingSystem.getFullName());
                headerSection.setOsPublisher(psOperatingSystem.getPublisher());
                headerSection.setOsProduct(psOperatingSystem.getProduct());
                headerSection.setOsEdition(psOperatingSystem.getEdition());
                headerSection.setOsMarketVersion(psOperatingSystem.getMarketVersion());
                headerSection.setOsVersion(psOperatingSystem.getVersion());
                headerSection.setOsUpdate(psOperatingSystem.getUpdate());
            }
            Hardware psHw = psAssetDetails.getHardware();
            if (psHw != null) {
                headerSection.setHwFullName(psHw.getFullName());
                headerSection.setHwProduct(psHw.getProduct());
                headerSection.setHwManufacturer(psHw.getManufacturer());
                headerSection.setHwModel(psHw.getModel());
            }

            AssetSummaryIdentificationSection identificationSection = new AssetSummaryIdentificationSection();
            identificationSection.setAssetId(psAssetDetails.getLeAssetId());
            if (psAssetDetails.getInterfaces() != null) {
                Map<String, Interface> interfacesMap = psAssetDetails.getInterfaces();
                for (Map.Entry<String, Interface> interfaceEntry: interfacesMap.entrySet()) {
                    if (!(interfaceEntry.getKey().equals("External"))) {
                        String curripAddress = interfaceEntry.getKey();
                        headerSection.setIpAddress(curripAddress);
                        // Determine if the address if ipv4 or ipv6
                        try {
                            if (curripAddress != null) {
                                InetAddress addressTmp = InetAddress.getByName(curripAddress);
                                if (addressTmp instanceof Inet4Address) {
                                    identificationSection.setIpv4Address(curripAddress);
                                } else if (addressTmp instanceof Inet6Address) {
                                    identificationSection.setIpv6Address(curripAddress);
                                }
                            }
                        } catch (Exception e) {

                        }
                        if (interfaceEntry.getValue() != null) {
                            String currHostName = interfaceEntry.getValue().getHostname();
                            identificationSection.setHostName(currHostName);
                            identificationSection.setFqdn(currHostName);

                            String currMacAddress = interfaceEntry.getValue().getMacAddress();
                            identificationSection.setMacAddress(currMacAddress);
                        }
                        if (psAsset != null) {
                            identificationSection.setNetbiosName(psAsset.getNetbiosName());
                        }
                        identificationSection.setAssetId(psAssetDetails.getLeAssetId());
                        break;
                    }
                }
            }

            /*
            if (psAssetDetails.getInterfaces() != null && psAssetDetails.getInterfaces().size() > 0) {
                Interface if0 = psAssetDetails.getInterfaces().get(0);
                if (if0 != null) {
                    identificationSection.setHostName(if0.getHostname());
                    identificationSection.setFqdn(if0.getHostname());
                    if (psAsset != null) {
                        identificationSection.setNetbiosName(psAsset.getNetbiosName());
                    }
                    identificationSection.setMacAddress(if0.getMacAddress());
                    headerSection.setIpAddress(if0.getAddress().get(0));

                    // Determine if the address is an ipv4 or ipv6 address
                    String thisAddress = if0.getAddress().get(0);
                    try {
                        if (thisAddress != null) {
                            InetAddress addressTmp = InetAddress.getByName(thisAddress);
                            if (addressTmp instanceof Inet4Address) {
                                identificationSection.setIpv4Address(thisAddress);
                            } else if (addressTmp instanceof Inet6Address) {
                                identificationSection.setIpv6Address(thisAddress);
                            }
                        }
                    } catch (Exception e) {

                    }
                    identificationSection.setAssetId(psAssetDetails.getLeAssetId());
                }
            }
            */

            AssetSummaryActivitySection assetSummaryActivitySection = new AssetSummaryActivitySection();
            assetSummaryActivitySection.setCreatedOn(psAssetDetails.getFirstSeen());
            assetSummaryActivitySection.setLastCheckedIn(psAssetDetails.getLastSeen());
            if (psAsset != null) {
                assetSummaryActivitySection.setLastSystemBoot(psAsset.getLastBoot());
                assetSummaryActivitySection.setLastUserLogin(psAsset.getLastLoggedOnUser());
            }

            itampsAssetDetailAssetSummary.setHeaderSection(headerSection);
            itampsAssetDetailAssetSummary.setIdentificationSection(identificationSection);
            itampsAssetDetailAssetSummary.setActivitySection(assetSummaryActivitySection);
        }

        return itampsAssetDetailAssetSummary;
    }


    // Retrieve asset details system information from cassandra
    public ITAMPSAssetDetailsSystemInformation getITAMPSAssetDetailsSystemInformation(String customerUUID, String leId, String leAssetId) throws ITAMDatabaseException {

        ITAMPSAssetDetailsSystemInformation itampsAssetDetailsSystemInformation = new ITAMPSAssetDetailsSystemInformation();

        log.info("Fetching asset details system information from cassandra.");
        // TODO: Get customerId from customerUUID
        //Long customerId = Long.parseLong(customerUUID);
        PSAssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsSystemInformation(customerUUID, leAssetId);

        if (psAssetDetails == null) {
            log.info("No PS asset details system information fetched from cassandra.");
        } else {
            // populate the specification section of System Information
            SystemInformationOSSpecSection systemInformationOSSpecSection = new SystemInformationOSSpecSection();
            PSOperatingSystem psOperatingSystem = psAssetDetails.getOperatingSystem();
            if (psOperatingSystem != null) {
                systemInformationOSSpecSection.setOsCategory(psOperatingSystem.getCategory());
                systemInformationOSSpecSection.setOsPublisher(psOperatingSystem.getPublisher());
                systemInformationOSSpecSection.setOsName(psOperatingSystem.getFullName());
                systemInformationOSSpecSection.setOsUpdate(psOperatingSystem.getUpdate());
                Confidence osConfidence = psOperatingSystem.getConfidence();
                if (osConfidence != null) {
                    if (osConfidence.getLevel() != null) {
                        systemInformationOSSpecSection.setConfidenceLevel(osConfidence.getLevel().name());
                    }
                    systemInformationOSSpecSection.setConfidencePercentage(osConfidence.getPercentage());
                }
            }
            itampsAssetDetailsSystemInformation.setOsSpecSection(systemInformationOSSpecSection);

            SystemInformationHWSpecSection systemInformationHWSpecSection = new SystemInformationHWSpecSection();
            Hardware psHw = psAssetDetails.getHardware();
            if (psHw != null) {
                systemInformationHWSpecSection.setHwCategory(psHw.getCategory());
                systemInformationHWSpecSection.setHwManufacturer(psHw.getManufacturer());
                systemInformationHWSpecSection.setHwProduct(psHw.getProduct());
                systemInformationHWSpecSection.setHwModel(psHw.getModel());
            }
            itampsAssetDetailsSystemInformation.setHwSpecSection(systemInformationHWSpecSection);

            List<SystemInformationUser> systemInformationUserList = new ArrayList<SystemInformationUser>();
            Map<String, AssetStringAttribute> userMap = psAssetDetails.getUsers();
            for (Map.Entry<String, AssetStringAttribute> userEntry: userMap.entrySet()) {
                //String userName = userEntry.getKey();
                //Long detectedOn = userEntry.getValue().getTimestamp();
                SystemInformationUser systemInformationUser = new SystemInformationUser();
                systemInformationUser.setUserName(userEntry.getKey());
                systemInformationUser.setDetectedOn(userEntry.getValue().getTimestamp());
                systemInformationUserList.add(systemInformationUser);

            }
            /*
            if (userList != null && userList.size() > 0) {
                for (AssetStringAttribute thisUser: userList) {
                    SystemInformationUser systemInformationUser = new SystemInformationUser();
                    systemInformationUser.setUserName(thisUser.getValue());
                    systemInformationUser.setDetectedOn(thisUser.getTimestamp());
                    systemInformationUserList.add(systemInformationUser);
                }
            }
            */
            itampsAssetDetailsSystemInformation.setUsersSectionList(systemInformationUserList);
        }
        return itampsAssetDetailsSystemInformation;
    }


    // Retrieve asset details network information from cassandra
    public ITAMPSAssetDetailsNetworkInformation getITAMPSAssetDetailsNetworkInformation(String customerUUID, String leId, String leAssetId) throws ITAMDatabaseException {

        ITAMPSAssetDetailsNetworkInformation itampsAssetDetailsNetworkInformation = new ITAMPSAssetDetailsNetworkInformation();

        log.info("Fetching asset details network information from cassandra.");
        // TODO: Get customerId from customerUUID
        //Long customerId = Long.parseLong(customerUUID);
        PSAssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsNetworkInformation(customerUUID, leAssetId);
        if (psAssetDetails == null) {
            log.info("No PS asset details network information fetched from cassandra.");
        } else {
            List<NetworkInformationInterface> networkInformationInterfaceList = new ArrayList<NetworkInformationInterface>();
            if (psAssetDetails.getInterfaces() != null) {
                Map<String, Interface> interfacesMap = psAssetDetails.getInterfaces();
                for (Map.Entry<String, Interface> interfaceEntry: interfacesMap.entrySet()) {
                    if (!(interfaceEntry.getKey().equals("External"))) {
                        NetworkInformationInterface networkInformationInterface = new NetworkInformationInterface();
                        String curripAddress = interfaceEntry.getKey();
                        // Determine if the address if ipv4 or ipv6
                        try {
                            if (curripAddress != null) {
                                InetAddress addressTmp = InetAddress.getByName(curripAddress);
                                if (addressTmp instanceof Inet4Address) {
                                    networkInformationInterface.setIpv4Address(curripAddress);
                                } else if (addressTmp instanceof Inet6Address) {
                                    networkInformationInterface.setIpv6Address(curripAddress);
                                }
                            }
                        } catch (Exception e) {

                        }
                        if (interfaceEntry.getValue() != null) {
                            String currInterfaceName = interfaceEntry.getValue().getInterfaceName();
                            networkInformationInterface.setInterfaceName(currInterfaceName);

                            String currMacAddress = interfaceEntry.getValue().getMacAddress();
                            networkInformationInterface.setMacAddress(currMacAddress);

                            String currDefaultGateway = interfaceEntry.getValue().getGatewayAddress();
                            networkInformationInterface.setDefaultGateway(currDefaultGateway);

                            String currDnsAddress = interfaceEntry.getValue().getDnsAddress();
                            networkInformationInterface.setDnsServer(currDnsAddress);
                        }
                        networkInformationInterfaceList.add(networkInformationInterface);

                    }
                }
            }
            /*
            if (psAssetDetails.getInterfaces() != null && psAssetDetails.getInterfaces().size() > 0) {
                for (Interface thisInterface : psAssetDetails.getInterfaces()) {
                    NetworkInformationInterface networkInformationInterface = new NetworkInformationInterface();
                    networkInformationInterface.setInterfaceName(thisInterface.getInterfaceName());
                    networkInformationInterface.setMacAddress(thisInterface.getMacAddress());

                    // Determine if the address is an ipv4 or ipv6 address
                    String thisAddress = thisInterface.getAddress().get(0);
                    try {
                        if (thisAddress != null) {
                            InetAddress addressTmp = InetAddress.getByName(thisAddress);
                            if (addressTmp instanceof Inet4Address) {
                                networkInformationInterface.setIpv4Address(thisAddress);
                            } else if (addressTmp instanceof Inet6Address) {
                                networkInformationInterface.setIpv6Address(thisAddress);
                            }
                        }
                    } catch (Exception e) {

                    }
                    networkInformationInterface.setDefaultGateway(thisInterface.getGatewayAddress());
                    networkInformationInterface.setDnsServer(thisInterface.getDnsAddress());
                    networkInformationInterfaceList.add(networkInformationInterface);
                }
            }
            */
            itampsAssetDetailsNetworkInformation.setNetworkInformationInterfaceList(networkInformationInterfaceList);
        }

        return itampsAssetDetailsNetworkInformation;
    }



    // Retrieve asset details open ports from cassandra
    public ITAMPSAssetDetailsOpenPorts getITAMPSAssetDetailsOpenPorts(String customerUUID, String leId, String leAssetId) throws ITAMDatabaseException {

        ITAMPSAssetDetailsOpenPorts itampsAssetDetailsOpenPorts = new ITAMPSAssetDetailsOpenPorts();

        /*
        log.info("Fetching asset details open ports from cassandra.");
        // TODO: Get customerId from customerUUID
        Long customerId = Long.parseLong(customerUUID);
        PSAssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsOpenPorts(customerId, leId, leAssetId);
        if (psAssetDetails == null) {
            log.info("No PS asset details open ports fetched from cassandra.");
        } else {
            List<DestinationPort> destinationPortList = new ArrayList<DestinationPort>();

            if (psAssetDetails.getSourcePorts() != null && psAssetDetails.getSourcePorts().size() > 0) {
                for (PSPort thisPort : psAssetDetails.getSourcePorts()) {
                    DestinationPort destinationPort = new DestinationPort();
                    destinationPort.setPort(thisPort.getPort());
                    destinationPort.setProtocol(thisPort.getProtocol());
                    destinationPort.setService(thisPort.getDetectedService());
                    destinationPort.setServiceDescription(thisPort.getDescription());
                    destinationPort.setDetectedOn(thisPort.getTimestamp());
                    destinationPortList.add(destinationPort);
                }
            }
            itampsAssetDetailsOpenPorts.setOpenPortList(destinationPortList);
        }
        */

        return itampsAssetDetailsOpenPorts;
    }




    // Retrieve asset details traffic summary from cassandra
    public ITAMPSAssetDetailsTrafficSummary getITAMPSAssetDetailsTrafficSummary(String customerUUID, String leId, String leAssetId) throws ITAMDatabaseException {

        ITAMPSAssetDetailsTrafficSummary itampsAssetDetailsTrafficSummary = new ITAMPSAssetDetailsTrafficSummary();

        /*
        log.info("Fetching asset details traffic information from cassandra.");
        // TODO: Get customerId from customerUUID
        Long customerId = Long.parseLong(customerUUID);
        List<PSTraffic> psTrafficList = itamPSAssetCassandraService.getPSAssetDetailsTraffic(customerId, leId, leAssetId);
        PSAssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsDestPortServicesTrafficLatest(customerId, leId, leAssetId);

        if ( (psTrafficList == null) || (psTrafficList.isEmpty()) ) {
            log.info("No PS asset details traffic information fetched from cassandra.");
        } else {
            // populate the top graph section of traffic information
            List<TrafficSummaryTopGraphData> trafficSummaryTopGraphDataList = new ArrayList<TrafficSummaryTopGraphData>();
            for (PSTraffic thisPSTraffic: psTrafficList) {
                TrafficSummaryTopGraphData trafficSummaryTopGraphData = new TrafficSummaryTopGraphData();
                trafficSummaryTopGraphData.setTimestamp(thisPSTraffic.getTimestamp());
                trafficSummaryTopGraphData.setIngressBytes(thisPSTraffic.getRxBytes());
                trafficSummaryTopGraphData.setEgressBytes(thisPSTraffic.getTxBytes());
                trafficSummaryTopGraphDataList.add(trafficSummaryTopGraphData);
            }

            TrafficSummaryDestPortServicesInfo trafficSummaryDestPortServicesInfo = new TrafficSummaryDestPortServicesInfo();
            if (psAssetDetails.getRxBytes() != null) {
                trafficSummaryDestPortServicesInfo.setIngressBytes(psAssetDetails.getRxBytes());
            }
            if (psAssetDetails.getTxBytes() != null) {
                trafficSummaryDestPortServicesInfo.setEgressBytes(psAssetDetails.getTxBytes());
            }

            List<TrafficSummaryDestPortServiceEntry> trafficSummaryDestPortServiceEntryList = new ArrayList<TrafficSummaryDestPortServiceEntry>();
            if (psAssetDetails.getDestPorts() != null && psAssetDetails.getDestPorts().size() > 0) {
                for (PSPort thisPort : psAssetDetails.getDestPorts()) {
                    TrafficSummaryDestPortServiceEntry trafficSummaryDestPortServiceEntry = new TrafficSummaryDestPortServiceEntry();
                    trafficSummaryDestPortServiceEntry.setPort(thisPort.getPort());
                    trafficSummaryDestPortServiceEntry.setProtocol(thisPort.getProtocol());
                    trafficSummaryDestPortServiceEntry.setService(thisPort.getDetectedService());
                    trafficSummaryDestPortServiceEntry.setServiceDescritpion(thisPort.getDescription());
                    trafficSummaryDestPortServiceEntry.setIngressBytes(thisPort.getRxBytes());
                    trafficSummaryDestPortServiceEntry.setEgressBytes(thisPort.getTxBytes());
                    trafficSummaryDestPortServiceEntryList.add(trafficSummaryDestPortServiceEntry);
                }
            }
            trafficSummaryDestPortServicesInfo.setTrafficSummaryDestPortServiceList(trafficSummaryDestPortServiceEntryList);
            itampsAssetDetailsTrafficSummary.setTrafficSummaryTopGraphDataList(trafficSummaryTopGraphDataList);
            itampsAssetDetailsTrafficSummary.setTrafficSummaryDestPortServicesInfo(trafficSummaryDestPortServicesInfo);

        }
        */
        return itampsAssetDetailsTrafficSummary;
    }




    // Retrieve asset details traffic summary from cassandra
    public TrafficSummaryDestPortServicesInfo getITAMPSAssetDetailsDestPortServicesTrafficInfo(String customerUUID, String leId, String leAssetId, Long timestamp) throws ITAMDatabaseException {

        TrafficSummaryDestPortServicesInfo trafficSummaryDestPortServicesInfo = new TrafficSummaryDestPortServicesInfo();

        /*
        log.info("Fetching asset details destination port services traffic information from cassandra.");
        // TODO: Get customerId from customerUUID
        Long customerId = Long.parseLong(customerUUID);
        PSTraffic psTraffic = itamPSAssetCassandraService.getPSAssetDetailsDestPortServicesTrafficForTimeStamp(customerId, leId, leAssetId, timestamp);

        if (psTraffic == null) {
            log.info("No PS asset details destination port services traffic information fetched from cassandra.");
        } else {
            // Populate the ingress, egress and the destination port services traffic list for the timestamp
            if (psTraffic.getRxBytes() != null) {
                trafficSummaryDestPortServicesInfo.setIngressBytes(psTraffic.getRxBytes());
            }
            if (psTraffic.getTxBytes() != null) {
                trafficSummaryDestPortServicesInfo.setEgressBytes(psTraffic.getTxBytes());
            }

            List<TrafficSummaryDestPortServiceEntry> trafficSummaryDestPortServiceEntryList = new ArrayList<TrafficSummaryDestPortServiceEntry>();
            if (psTraffic.getDestPorts() != null && psTraffic.getDestPorts().size() > 0) {
                for (PSPort thisPort : psTraffic.getDestPorts()) {
                    TrafficSummaryDestPortServiceEntry trafficSummaryDestPortServiceEntry = new TrafficSummaryDestPortServiceEntry();
                    trafficSummaryDestPortServiceEntry.setPort(thisPort.getPort());
                    trafficSummaryDestPortServiceEntry.setProtocol(thisPort.getProtocol());
                    trafficSummaryDestPortServiceEntry.setService(thisPort.getDetectedService());
                    trafficSummaryDestPortServiceEntry.setServiceDescritpion(thisPort.getDescription());
                    trafficSummaryDestPortServiceEntry.setIngressBytes(thisPort.getRxBytes());
                    trafficSummaryDestPortServiceEntry.setEgressBytes(thisPort.getTxBytes());
                    trafficSummaryDestPortServiceEntryList.add(trafficSummaryDestPortServiceEntry);
                }
            }
            trafficSummaryDestPortServicesInfo.setTrafficSummaryDestPortServiceList(trafficSummaryDestPortServiceEntryList);
        }
        */
        return trafficSummaryDestPortServicesInfo;
    }


}
