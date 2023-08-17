package com.qualys.itam.psapi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualys.elasticsearch.config.IndexSearchKey;
import com.qualys.elasticsearch.search.GroupByQuery;
import com.qualys.itam.cache.caches.CatalogArtifactCache;
import com.qualys.itam.cache.caches.TagCache;
import com.qualys.itam.cache.exception.ITAMCacheException;
import com.qualys.itam.ps.common.schema.PSSchemaConstants;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.udts.*;
import com.qualys.itam.psapi.cache.CustomerMigrationStatusCache;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.cassandra.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.config.ElasticSearchConfig;
import com.qualys.itam.psapi.config.ITAMPSApiConfiguration;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.constants.AssetGroupByAttribute;
import com.qualys.itam.psapi.elasticsearch.GroupByType;
import com.qualys.itam.psapi.elasticsearch.code.QQLValidationError;
import com.qualys.itam.psapi.elasticsearch.response.*;
import com.qualys.itam.psapi.elasticsearch.service.AbstractElasticService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticInnerHitsService;
import com.qualys.itam.psapi.elasticsearch.service.ElasticSearchService;
import com.qualys.itam.psapi.elasticsearch.util.ElasticSearchUtil;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.exception.ServiceException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.jobs.CustomerDataMigrationJob;
import com.qualys.itam.psapi.model.Cassandra.*;
import com.qualys.itam.ps.common.schema.grc.GRCAssetDetails;
import com.qualys.itam.psapi.model.elasticsearch.*;
import com.qualys.itam.psapi.repository.grc.AssetRepository;
import com.qualys.itam.psapi.response.*;
import com.qualys.itam.psapi.service.helper.sort.asset.*;
import com.qualys.itam.psapi.service.util.AssetESUtils;
import com.qualys.itam.psapi.util.APIUtils;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.schema.dto.TagDto;
import com.qualys.itam.schema.dto.catalog.*;
import com.qualys.itam.service.config.ApplicationContextProvider;
import com.qualys.itam.service.exception.ITAMException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.ArrayUtils;
import org.elasticsearch.search.SearchHit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static com.qualys.itam.psapi.constants.MigrationStatusEnum.*;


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

    @Autowired
    private ITAMPSTrafficESService trafficESService;
    @Autowired
    private ITAMPSTrafficESServiceV2 trafficESServiceV2;

    @Autowired
    private ElasticInnerHitsService innerHitsService;

    @Autowired
    private ElasticSearchUtil elasticSearchUtil;

    @Autowired
    private ElasticSearchConfig esConfig;

    @Autowired
    private AssetESUtils assetESUtils;

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    TagCache tagCache;

    @Autowired
    CustomerMigrationStatusCache customerMigrationStatusCache;

    @Autowired
    private APIUtils apiUtils;

    @Autowired
    ElasticSearchService elasticSearchService;

    @Autowired
    ITAMPSApiConfiguration itampsApiConfiguration;

    @Autowired
    AssetRepository assetRepository;



    // Get list of aset ids and total count from elastic search
    // Retrieve asset details and other details from cassandra
    // Build a result from the total count and read details.
    public ITAMPSAssetSearchResponse paginationSearch(String customerUUID, String userUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ValidationException, ITAMDatabaseException {
        Instant startESTime = Instant.now();
        //flag for using scroll
        Boolean useScroll = false;
        ESAssetIdsSearchResult elasticResult = itamAssetElasticSearchService.paginationSearchForAssetIds(customerUUID, userUUID, filterQuery, pageNumber, pageSize, sort, startDate, endDate,useScroll);
        Instant endESTime = Instant.now();
        long timeElapsedEs = Duration.between(startESTime, endESTime).toMillis();
        log.info("Fetching asset details from ES for customerUUID: " + customerUUID + " took " + timeElapsedEs + "ms.");

        ITAMPSAssetSearchResponse itamPsAssetSearchResponse = new ITAMPSAssetSearchResponse();
        itamPsAssetSearchResponse.setTotalCount(elasticResult.getTotalCount());
        log.info("Total no. of matching assets found in ES : {}", elasticResult.getTotalCount());

        log.info("Fetching asset details from cassandra.");
        List<AssetDetails> psAssetDetailsDTOList = new ArrayList<>();

        Instant outerStartCassTime = Instant.now();
        long processingStartTime = System.nanoTime();
        int cassandraMissCount = 0;
        for (String assetUUID : elasticResult.getIds()) {
            log.info("Fetching asset details from cassandra for customer UUID: " + customerUUID + " and assetUUID: " + assetUUID);
            Instant startCassTime = Instant.now();
            AssetDetails psAssetDetails = itamPSAssetCassandraService.getByCustUUIDAndAssetUUID(elasticResult.getCustomerId(), assetUUID);
            if (psAssetDetails != null) {
                psAssetDetailsDTOList.add(psAssetDetails);
            } else {
                cassandraMissCount += 1;
                log.error("Asset with UUID [{}] for customer UUID: [{}] could not be found in cassandra.", assetUUID, customerUUID);
            }
            Instant finishCassTime = Instant.now();
            long timeElapsed = Duration.between(startCassTime, finishCassTime).toMillis();
            log.info("Fetching asset details from Cassandra for assetUUID: " + assetUUID + " took " + timeElapsed + "ms.");
        }

        if (cassandraMissCount > 0) {
            log.error("[{}] assets could not be found in cassandra.", cassandraMissCount);
        }
        long processingTime = System.nanoTime() - processingStartTime;
        monitoringConfig.getItamPsAssetApiCassTimer().record(processingTime, TimeUnit.NANOSECONDS);
        Instant outerFinishCassTime = Instant.now();
        long totalCassTimeElapsed = Duration.between(outerStartCassTime, outerFinishCassTime).toMillis();
        log.info("Total time taken to fetch " + elasticResult.getIds().size() + " assets from Cassandra took " + totalCassTimeElapsed + " ms.");

        List<ITAMPSAssetSearchResult> itamPsAssetSearchResults = null;
        if (!CollectionUtils.isNullOrEmpty(psAssetDetailsDTOList)) {
            itamPsAssetSearchResults = new ArrayList<>();
            for (AssetDetails psAssetDetailsDTO : psAssetDetailsDTOList) {
                ITAMPSAssetSearchResult itampsAssetSearchResult = buildITAMAssetSearchResult(psAssetDetailsDTO);
                itamPsAssetSearchResults.add(itampsAssetSearchResult);
            }

            itamPsAssetSearchResponse.setItamPSAssetSearchResults(itamPsAssetSearchResults);
        } else {
            log.info("No matching assets found in cassandra.");
            itamPsAssetSearchResponse.setItamPSAssetSearchResults(new ArrayList<>());
        }

        return itamPsAssetSearchResponse;
    }

    public ITAMPSAssetSearchResponse initiateMigrationOfAssetsToGRC(String customerUUID, String userUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ValidationException, ITAMException, InterruptedException, ITAMCassandraException, JsonProcessingException {
        Instant startESTime = Instant.now();
        /**
         * Sending scroll as true since we have to fetch more than 10K records
         */
        Boolean useScroll = true;
        ESAssetIdsSearchResult elasticResult = itamAssetElasticSearchService.paginationSearchForAssetIds(customerUUID, userUUID, filterQuery, pageNumber, pageSize, sort, startDate, endDate,useScroll);
        //ESAssetIdsSearchResult elasticResult = new ESAssetIdsSearchResult();
        Instant endESTime = Instant.now();
        /*elasticResult.getIds().clear();
        elasticResult.getIds().add("93aa48fb-30df-36bd-b0bd-f320aab304fe");
        elasticResult.setTotalCount(1);
        LinkedHashMap<String, Long> map = new LinkedHashMap<>();
        map.put("93aa48fb-30df-36bd-b0bd-f320aab304fe",1L);
        elasticResult.setCount(map);*/
        long timeElapsedEs = Duration.between(startESTime, endESTime).toMillis();
        log.info("Fetching asset UUID's from ES for customerUUID: " + customerUUID + " took " + timeElapsedEs + "ms.");
        ITAMPSApiConfiguration.CUSTOMER_MIGRATION_FAILURE_COUNT_MAP.put(customerUUID,new AtomicLong(0));
        long assetCount = elasticResult.getTotalCount();
        log.info("no of assets fetched from ES for customer [{}] is [{}]",customerUUID, assetCount);
        int totalNoOfBatches = (int)(assetCount % esConfig.getCassBatchSize() == 0 ? (assetCount / esConfig.getCassBatchSize()) : (assetCount / esConfig.getCassBatchSize()+1)  );
        ExecutorService executorService = Executors.newFixedThreadPool(esConfig.getCustomerMigrationThreadCount());
        CountDownLatch latch = new CountDownLatch(totalNoOfBatches);
        AtomicInteger atomicCount = new AtomicInteger(0);
        AtomicInteger cassMissCount = new AtomicInteger(0);
        for( long i = 0; i < elasticResult.getTotalCount(); i = i + esConfig.getCassBatchSize()) {
            long limitSize = esConfig.getCassBatchSize();
            List<String> assetUUIDBatchedList = new ArrayList<>();
            assetUUIDBatchedList.addAll(elasticResult.getIds().stream().sorted().skip(i).limit(limitSize).collect(Collectors.toList()));
            CustomerDataMigrationJob job = ApplicationContextProvider.getApplicationContext().getBean(CustomerDataMigrationJob.class);
            Map<String,Object> batchDataMap = new HashMap<>();
            batchDataMap.put("list", assetUUIDBatchedList);
            batchDataMap.put("customerUUID",customerUUID);
            batchDataMap.put("latch",latch);
            batchDataMap.put("atomicCount", atomicCount);
            batchDataMap.put("cassMissAtomicCount",cassMissCount);
            job.init(batchDataMap);
            executorService.execute(job);
        }
        try {
            latch.await(esConfig.getCountdownLatchTimeout(),TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            log.error("Customer migration job interrupted , exception is ",e);
            customerMigrationStatusCache.put(customerUUID,FAILED.toString(), esConfig.getCustomerMigrationStatusTtl());
            throw e;
        }

        long failureCount = ITAMPSApiConfiguration.CUSTOMER_MIGRATION_FAILURE_COUNT_MAP.get(customerUUID).get();
        log.info("total no of assets failed for customer [{}] is [{}] out of [{}]", customerUUID,failureCount, assetCount);
        long percentFailure = 0L;
        if(failureCount != 0 && assetCount != 0) {
            percentFailure = (failureCount / assetCount) * 100;
        }
        log.info("migration failure percentage for customer [{}] is [{}]",customerUUID,percentFailure);
        //TODO Need to put into the yml file URGENT
        if(percentFailure <= esConfig.getFailurePercentThreshold()){
            customerMigrationStatusCache.put(customerUUID,COMPLETED.toString(), esConfig.getCustomerMigrationStatusTtl());
        }else {
            customerMigrationStatusCache.put(customerUUID,FAILED.toString(), esConfig.getCustomerMigrationStatusTtl());
        }

        return  new ITAMPSAssetSearchResponse();

    }

    private List<ITAMPSAssetSearchResult> sortAssetsList(List<ITAMPSAssetSearchResult> itamAssetSearchResults, String sortField, String sortOrder) {
        ITAMPSAssetSearchResultComparator fieldComparator = null;
        switch (sortField) {
            case Constants.ORDERBYASSET_NAME:
                fieldComparator = new AssetNameComparator(sortOrder);
                break;
            case Constants.ORDERBYASSET_OS_FULLNAME:
                fieldComparator = new OSToken1Comparator(sortOrder);
                break;
            case Constants.ORDERBYASSET_HW_FULLNAME:
                fieldComparator = new HardwareToken1Comparator(sortOrder);
                break;
            case Constants.ORDERBYASSET_LAST_LOGIN_USER:
                fieldComparator = new LastLoginUserComparator(sortOrder);
                break;
            case Constants.ORDERBYASSET_INVENTORY_LASTUPDATED:
                fieldComparator = new InventoryLastUpdatedComparator(sortOrder);
                break;
            default:
                throw new RuntimeException("Sort by " + sortField + "not supported.");
        }
        Collections.sort(itamAssetSearchResults, fieldComparator);
        return itamAssetSearchResults;
    }

    private ITAMPSAssetSearchResult buildITAMAssetSearchResult(AssetDetails psAssetDetailsDTO) {
        log.debug("Reconciled asset details read from cassandra : [{}]", psAssetDetailsDTO);
        ITAMPSAssetSearchResult itamPsAssetSearchResult = null;
        if (psAssetDetailsDTO == null) {
            log.debug("Asset details after parsing cassandra result : [{}]", itamPsAssetSearchResult);
            return null;
        }

        itamPsAssetSearchResult = new ITAMPSAssetSearchResult();

        // set Id (leAssetId)
        itamPsAssetSearchResult.setAssetUUID(psAssetDetailsDTO.getAssetUUID());

        // set leId
        itamPsAssetSearchResult.setLeid(psAssetDetailsDTO.getLeId());

        // set PSAssetInfo
        PSAsset asset = psAssetDetailsDTO.getAsset();
        //Set<PSInterface> psInterface = psAssetDetailsDTO.getInterfaces();
        //Setting interfaces here
        List<IPInterface> ipInterfaces = new ArrayList<IPInterface>();
        PSAssetInfo assetInfo = new PSAssetInfo();
        if (psAssetDetailsDTO.getInterfaces() != null && !(psAssetDetailsDTO.getInterfaces().isEmpty())) {

            for (PSInterface i : psAssetDetailsDTO.getInterfaces()) {
                // DownloadIPInterface ipInterface = new DownloadIPInterface();
                IPInterface ipInterface = new IPInterface();
                if (i.getHostname() != null) {
                    ipInterface.setHostname(i.getHostname());
                }
                if (i.getMacAddress() != null) {
                    ipInterface.setMacAddress(i.getMacAddress());
                }
                //ipInterface.setAddresses(i.getAddress());
                if (i.getAddress() != null) {
                    ipInterface.setIpAddresses(i.getAddress());
                }
                if (i.getIsActive() != null) {
                    ipInterface.setActive(i.getIsActive());
                } else {
                    ipInterface.setActive(true);
                }
                if (i.getInactiveTimestamp() != null) {
                    ipInterface.setInactiveTimestamp(i.getInactiveTimestamp());
                }
                if (i.getReleasedAddress() != null) {
                    ipInterface.setReleasedIpAddresses(i.getReleasedAddress());
                }
                ipInterfaces.add(ipInterface);
            }

            assetInfo.setIpInterfaces(ipInterfaces);

        }

        // read details from asset
        if (asset != null) {

            assetInfo.setName(asset.getName());
            itamPsAssetSearchResult.setAsset(assetInfo);

            List<TagInfo> tagInfos = new ArrayList<>();
            if (psAssetDetailsDTO.getTagIds() != null) {
                Set<Long> tgids = psAssetDetailsDTO.getTagIds();
                if (!tgids.isEmpty()) {

                    Set<String> tgIdsString = tgids.stream().map(tgid -> Long.toString(tgid)).collect(Collectors.toSet());
                    List<String> rawTagData = tagCache.getMultiple(tgIdsString);

                    if (rawTagData != null && !rawTagData.isEmpty()) {
                        for (String tagDataString : rawTagData) {
                            try {
                                if (tagDataString != null) {
                                    TagDto tagDto = objectMapper.readValue(tagDataString, TagDto.class);
                                    if (tagDto != null) {
                                        TagInfo tagInfo = new TagInfo();
                                        tagInfo.setTagId(tagDto.getTagId());
                                        tagInfo.setTagName(tagDto.getName());
                                        tagInfo.setBackgroundColor(tagDto.getBackgroundColor());
                                        tagInfo.setForegroundColor(tagDto.getForegroundColor());
                                        tagInfos.add(tagInfo);
                                    }
                                }

                            } catch (Exception e) {
                                log.info("Error while getting tag data from cache for tagids [{}]", tgIdsString);

                            }
                        }
                    }

                }
            }

            itamPsAssetSearchResult.setTag(tagInfos);

            // set lastLogon
            itamPsAssetSearchResult.setLastLogon(asset.getLastLoggedOnUser());

            //set asset activation info
            itamPsAssetSearchResult.setActivatedForModules(psAssetDetailsDTO.getActivatedForModules());
            itamPsAssetSearchResult.setActivatedIps(psAssetDetailsDTO.getActivatedIps());

        }


        // set OS info
        PSOperatingSystem os = psAssetDetailsDTO.getOperatingSystem();
        if (os != null) {
            OSInfo osInfo = new OSInfo();
            osInfo.setFullName(os.getFullName());
            osInfo.setOsCategory1(APIUtils.checkAndHandleNA(os.getCategory1()));
            osInfo.setOsCategory2(APIUtils.checkAndHandleNA(os.getCategory2()));
            // TODO : Confirm
            osInfo.setOsProductName(APIUtils.checkAndHandleNA(os.getProduct()));
            osInfo.setOsEdition(APIUtils.checkAndHandleNA(os.getEdition()));
            osInfo.setOsMarketVersion(APIUtils.checkAndHandleNA(os.getMarketVersion()));
            osInfo.setOsUpdate(APIUtils.checkAndHandleNA(os.getUpdate()));
            osInfo.setOsVersion(APIUtils.checkAndHandleNA(os.getVersion()));
            if (os.getConfidence() != null) {
                osInfo.setOsConfidenceLevel(os.getConfidence().getLevel() == null ? "" : os.getConfidence().getLevel().toString());
                osInfo.setOsConfidencePercentage(os.getConfidence().getPercentage() == null ? 0L : os.getConfidence().getPercentage());
            }
            osInfo.setToken1(os.getToken1());
            osInfo.setToken2(os.getToken2());
            osInfo.setToken3(os.getToken3());
            itamPsAssetSearchResult.setOperatingSystem(osInfo);
        }

        // set hardware info
        PSHardware hardware = psAssetDetailsDTO.getHardware();
        if (hardware != null) {
            HardwareInfo hardwareInfo = new HardwareInfo();
            hardwareInfo.setHwCategory1(APIUtils.checkAndHandleNA(hardware.getCategory1()));
            hardwareInfo.setHwCategory2(APIUtils.checkAndHandleNA(hardware.getCategory2()));
            hardwareInfo.setFullName(hardware.getFullName());
            hardwareInfo.setHwProductName(APIUtils.checkAndHandleNA(hardware.getProduct()));
            hardwareInfo.setHwProductModel(APIUtils.checkAndHandleNA(hardware.getModel()));
            hardwareInfo.setManufacturer(APIUtils.checkAndHandleNA(hardware.getManufacturer()));
            hardwareInfo.setToken1(hardware.getToken1());
            hardwareInfo.setToken2(hardware.getToken2());
            hardwareInfo.setToken3(hardware.getToken3());
            if (hardware.getConfidence() != null) {
                hardwareInfo.setHwConfidenceLevel(hardware.getConfidence().getLevel() == null ? "" : hardware.getConfidence().getLevel().toString());
                hardwareInfo.setHwConfidencePercentage(hardware.getConfidence().getPercentage() == null ? 0L : hardware.getConfidence().getPercentage());
            }

            if (hardware.getLifecycle() != null) {
                HardwareInfo.LifeCycle lifeCycle = new HardwareInfo.LifeCycle();
                lifeCycle.setStage(hardware.getLifecycle().getStage()); // TODO : Rename
                // The above should be
                // lifeCycle.setStage(hardware.getLifecycle().getStage());

                lifeCycle.setGaDate(APIUtils.getDate(hardware.getLifecycle().getGa()));
                hardwareInfo.setLifeCycle(lifeCycle);
            }
            itamPsAssetSearchResult.setHardware(hardwareInfo);
        }

        PSInventory inventory = psAssetDetailsDTO.getInventory();
        if (inventory != null) {
            InventoryInfo inventoryInfo = new InventoryInfo();
            inventoryInfo.setLastUpdated(APIUtils.getDate(inventory.getLastUpdated()));
            inventoryInfo.setCreated(APIUtils.getDate(inventory.getCreated()));
            inventoryInfo.setSource(inventory.getSource());
            inventoryInfo.setScannerLastLocation(inventory.getLastLocation());
            itamPsAssetSearchResult.setInventory(inventoryInfo);
        }
        log.debug("Asset details after parsing cassandra result : [{}]", itamPsAssetSearchResult);
        return itamPsAssetSearchResult;
    }


    public ElasticResult countQuery(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String interval, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException {
        log.info("Processing count request for assets.");
        // Translate the groupBy list into list of equivalent ES attributes.
        List<String> esGroupByList = new ArrayList<>();

        if (!CollectionUtils.isNullOrEmpty(groupByList)) {
            for (String groupByAttr : groupByList) {
                AssetGroupByAttribute assetGroupByAttribute = AssetGroupByAttribute.forAttributeValue(groupByAttr);
                if (assetGroupByAttribute != null) {
                    esGroupByList.add(assetGroupByAttribute.getCountGroupByToken());
                } else {
                    esGroupByList.add(groupByAttr);
                }
            }
        }
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, esGroupByList, limit, sort, interval, startDate, endDate, false, false, pageNumber, pageSize);

        LinkedHashMap<String, Long> buckets = (LinkedHashMap<String, Long>) elasticResult.getCount();

        // TODO : Revisit for sort order.
        if (buckets.containsKey(Constants.NA_ARTIFACT_VALUE)) {
            long naCount = buckets.remove(Constants.NA_ARTIFACT_VALUE);
            buckets.put(Constants.EMPTY_ARTIFACT_VALUE, naCount);
        }
        if (buckets.containsKey(Constants.EMPTY_ARTIFACT_VALUE)) {
            buckets.remove(Constants.EMPTY_ARTIFACT_VALUE);
        }
        //check if group by is for typingConfidence, if yes build new bucket for Unidentified
        if (esGroupByList.contains(AssetGroupByAttribute.OS_CONFIDENCE_LEVEL.getCountGroupByToken())) {
            this.buildUnidentifiedBucket(elasticResult);
            /*supporting limit here according the user input , limit was not working here because unidentified bucket
            we are building here so it was giving one more result than page size provided
             */
            LinkedHashMap<String, Long> sortedResult = CollectionUtils.sortByValue(elasticResult.getCount());
            LinkedHashMap<String, Long> res = new LinkedHashMap<>();
            if (pageNumber != null && pageNumber != null) {
                int count = 0;
                for (Map.Entry<String, Long> entry : sortedResult.entrySet()) {
                    res.put(entry.getKey(), entry.getValue());
                    count++;
                    if (count == pageSize) {
                        break;
                    }
                }
            }
            elasticResult.setCount(res);
        } else {
            elasticResult.setCount(buckets);
        }

        return elasticResult;
    }

    private void buildUnidentifiedBucket(ElasticResult elasticResult) {
        try {
            long totalAssetCount = elasticResult.getTotalCount();
            long totalBucketCount = 0;
            for (Map.Entry<String, Long> entry : elasticResult.getCount().entrySet()) {
                totalBucketCount = totalBucketCount + entry.getValue();
            }
            Long unidentifiedBucketCount = totalAssetCount - totalBucketCount;
            if (unidentifiedBucketCount > 0) {
                elasticResult.getCount().put(Constants.UNIDENTIFIED_ARTIFACT_VALUE, unidentifiedBucketCount);
            }
        } catch (Exception e) {
            log.error("Error while adding new bucket Unidentified for os typing confidence", e);
        }
    }

    private ITAMGrpByResponse formattedCountQuery(String customerUUID, String userUUID, List<String> groupByList, String filterQuery, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException {
        // Translate the groupBy list into list of equivalent ES attributes.
        List<String> esGroupByList = new ArrayList<>();

        if (!CollectionUtils.isNullOrEmpty(groupByList)) {
            for (String groupByAttr : groupByList) {
                AssetGroupByAttribute assetGroupByAttribute = AssetGroupByAttribute.forAttributeValue(groupByAttr);
                if (assetGroupByAttribute != null) {
                    esGroupByList.add(assetGroupByAttribute.getCountGroupByToken());
                } else {
                    esGroupByList.add(groupByAttr);
                }
            }
        }

        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, esGroupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> aggrFieldWithCountMap = elasticResult.getCount();
        /*// Commenting out the below code to remove Constants.EMPTY_ARTIFACT_VALUE from the group by buckets.
        // We will not remove Constants.EMPTY_ARTIFACT_VALUE from the result for group by operations.
        if (aggrFieldWithCountMap != null) {
            aggrFieldWithCountMap.remove(Constants.EMPTY_ARTIFACT_VALUE);
        }*/
        for (Map.Entry<String, Long> entry : aggrFieldWithCountMap.entrySet()) {
            LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
            currGroupByEntryFields.put(groupByList.get(0), APIUtils.checkAndHandleNA(entry.getKey()));
            long currGroupByEntryCount = entry.getValue();
            GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
            currRespEntry.setCount(currGroupByEntryCount);
            currRespEntry.setFields(currGroupByEntryFields);
            groupByIdResponseList.add(currRespEntry);
        }
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    private ITAMGrpByResponse formattedCountQueryOpenPort(String customerUUID, String userUUID, List<String> groupByList, String groupByToken, String filterQuery, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ValidationException {

        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticBiFieldGroupByResult result = itamAssetElasticSearchService.subGrpByForOpenPorts(customerUUID, userUUID, filterQuery, groupByList, sort, startDate, endDate, false, GroupByType.COUNT.name(), GroupByType.COUNT.name(), limit, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.esProcessingTagTimer.record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Fetching details for groupByOpenPortsAndProtocol from ES for customerUUID: " + customerUUID + " took " + esTimeElapsed + "ms.");
        List<SubGroupByResponseEntry> subGroupByResults = result.getCount();
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(result.getTotalCount());
        itamGrpByResponse.setBucketCount(result.getBucketCount());

        /*
        // Commenting out the below code to remove Constants.EMPTY_ARTIFACT_VALUE from the group by buckets.
        // We will not remove Constants.EMPTY_ARTIFACT_VALUE from the result for group by on non-catalog tokens.
        if (subGroupByResults != null) {
            subGroupByResults.remove(Constants.EMPTY_ARTIFACT_VALUE);
        }
        */
        for (SubGroupByResponseEntry entry : subGroupByResults) {
            if (!CollectionUtils.isNullOrEmpty(entry.getSubFields())) {

                for (SubGroupByResponseEntry subEntry : entry.getSubFields()) {
                    GenericGroupByIdResponseEntry e = new GenericGroupByIdResponseEntry();
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    currGroupByEntryFields.put(groupByToken, APIUtils.checkAndHandleNA(entry.getFields() != null ? (String) entry.getFields() : null));
                    currGroupByEntryFields.put("openPort.protocol", (String) subEntry.getFields());
                    e.setFields(currGroupByEntryFields);
                    e.setCount(subEntry.getCount());
                    groupByIdResponseList.add(e);
                }
            }
        }

        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    private ITAMGrpByResponse getPaginatedResultForOpenPorts(Long pageNumber, Long pageSize, ITAMGrpByResponse itamGrpByResponse) {

        if (pageNumber.longValue() < 0)
            return itamGrpByResponse;
        List<GenericGroupByIdResponseEntry> filteredList = new ArrayList<>(itamGrpByResponse.getGenericGroupByIdResponseEntries().stream().skip(pageNumber * pageSize).limit((pageSize)).collect(Collectors.toList()));

        return ITAMGrpByResponse.builder()
                .genericGroupByIdResponseEntries(filteredList)
                .bucketCount(itamGrpByResponse.getBucketCount())
                .totalCount(itamGrpByResponse.getTotalCount())
                .build();
    }

    public ITAMGrpByResponse groupByAssetInfo(String customerUUID, String userUUID, String groupByToken, String filterQuery, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, ValidationException, IOException {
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
            groupBy.add("operatingSystem.categoryId");
            groupBy.add("operatingSystem.productId");
            itamGrpByResponse = groupByOsName(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("operatingSystem.edition")) {
            groupBy.add("operatingSystem.editionId");
            itamGrpByResponse = groupByOsEdition(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("operatingSystem.category")) {
            groupBy.add("operatingSystem.categoryId");
            itamGrpByResponse = groupByOsCategory(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("operatingSystem.publisher")) {
            groupBy.add("operatingSystem.publisherId");
            itamGrpByResponse = groupByOsPublisher(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("operatingSystem.marketVersion")) {
            groupBy.add("operatingSystem.marketVersionId");
            itamGrpByResponse = groupByOsMarketVersion(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("operatingSystem.version")) {
            groupBy.add("operatingSystem.versionId");
            itamGrpByResponse = groupByOsVersion(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("hardware.product")) {
            groupBy.add("hardware.categoryId");
            groupBy.add("hardware.productId");
            itamGrpByResponse = groupByHwProductTwoLevel(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("hardware.model")) {
            groupBy.add("hardware.categoryId");
            groupBy.add("hardware.modelId");
            itamGrpByResponse = groupByHwModelTwoLevel(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("hardware.category")) {
            groupBy.add("hardware.categoryId");
            itamGrpByResponse = groupByHwCategory(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("hardware.manufacturer")) {
            groupBy.add("hardware.manufacturerId");
            itamGrpByResponse = groupByHwPublisher(customerUUID, userUUID, filterQuery, groupBy, limit, sort, startDate, endDate, pageNumber, pageSize);
        } else if (groupByToken.equals("openPorts.port")) {
            groupBy.add("openPorts.port");
            groupBy.add("openPorts.protocol");
            itamGrpByResponse = formattedCountQueryOpenPort(customerUUID, userUUID, groupBy, groupByToken, filterQuery, limit, sort, startDate, endDate, pageNumber, pageSize);

        } else {
            groupBy.add(groupByToken);
            itamGrpByResponse = formattedCountQuery(customerUUID, userUUID, groupBy, filterQuery, limit, sort, startDate, endDate, pageNumber, pageSize);
        }

        // Apply sort here:
         /*
            sort parameter looks like [{"operatingSystem.name":"asc"}] or [{"operatingSystem.name":"desc"}] for sorting by the operating System name column for example
        */
        boolean needPagination = true;
        if (sort == null || sort.isEmpty()) {
            // Note : Default sorting for group by is on count
            sort = "[{\"count\":\"desc\"}]";
            log.debug("Using default sorting scheme : {}", sort);
        }

        if (sort != null && !sort.isEmpty()) {
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sort);
            log.debug("sort parameter map : {}", sortParamMap);

            if (((!(sortParamMap.containsKey(Constants.COUNT)) && ((groupBy.size() > 0) && !(sortParamMap.containsKey(groupBy.get(0))))) && !(sortParamMap.containsKey("accounts.username"))) || (groupByToken.equals("operatingSystem.name")) || (groupByToken.equals("hardware.product")) || (groupByToken.equals("hardware.model")) || (groupByToken.equals("openPorts.port") && (sortParamMap.containsKey(Constants.COUNT)))) {
                // Perform sorting and pagination.
                // If (sortParamMap.containsKey(Constants.COUNT)) || (sortParamMap.containsKey(groupByToken)), then we would have handled sorting at the ES aggregation level itself as
                // well as handled pagination right after the ES aggregation itself
                Iterator<String> iterator = sortParamMap.keySet().iterator();
                while (iterator.hasNext()) {
                    String key = iterator.next();
                    if (Constants.ASC.equalsIgnoreCase(sortParamMap.get(key)))
                        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByResultSort(itamGrpByResponse.getGenericGroupByIdResponseEntries(), key, Constants.ASC));
                    else if (Constants.DESC.equalsIgnoreCase(sortParamMap.get(key)))
                        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByResultSort(itamGrpByResponse.getGenericGroupByIdResponseEntries(), key, Constants.DESC));
                    else
                        throw new ServiceException(QQLValidationError.QQL_INVALID_SORT_PARAM_EXCEPTION, String.format("Invalid sort parameter %s in %s Valid parameters are asc, desc, count_asc, count_desc", sortParamMap.get(key), key));
                }

                // perform pagination now
                /*!(groupByToken.equals("openPorts.port") condition has been added becuase in case of groupBy openPorts pagination method was getting
                        called twice so while pagination it was giving blank record.*/

                if ((pageSize > 0 && pageSize.longValue() < itamGrpByResponse.getBucketCount())) {
                    needPagination = false;
                    itamGrpByResponse = getPaginatedResultAfterSorting(pageNumber, pageSize, itamGrpByResponse);
                }

            }
        }
        /*
         This below method has been called in case of bifield group by in case of open Ports if above sorting and pagination is not called then below method of pagination will be called
         This is to make sure that pagination happen only once otherwise it will give blank resut except page 0
         */
        if (groupByToken.equals("openPorts.port") && needPagination) {
            itamGrpByResponse = sortAndPaginationForGrpByOpenPorts(sort, itamGrpByResponse, pageSize, pageNumber);
        }

        return itamGrpByResponse;
    }

    public ITAMGrpByResponse getPaginatedResultAfterSorting(Long pageNumber, Long pageSize, ITAMGrpByResponse itamGrpByResponse) {
        if (pageNumber.longValue() < 0)
            return itamGrpByResponse;

        //Filtering bucket keys based on the pagination parameters
        List<GenericGroupByIdResponseEntry> genericGroupByIdResponseEntriesPaged = new ArrayList<>(itamGrpByResponse.getGenericGroupByIdResponseEntries().stream().skip(pageNumber * pageSize).limit((pageSize)).collect(Collectors.toList()));

        return ITAMGrpByResponse.builder()
                .totalCount(itamGrpByResponse.getTotalCount())
                .bucketCount(itamGrpByResponse.getBucketCount())
                .genericGroupByIdResponseEntries(genericGroupByIdResponseEntriesPaged)
                .build();
    }

    private List<GenericGroupByIdResponseEntry> groupByResultSort(List groupByIdResponseList, String sortField, String sortOrder) {

        if ("count".equalsIgnoreCase(sortField)) {
            Collections.sort(groupByIdResponseList, new Comparator<GenericGroupByIdResponseEntry>() {
                @Override
                public int compare(GenericGroupByIdResponseEntry o1, GenericGroupByIdResponseEntry o2) {
                    if (Constants.ASC.equalsIgnoreCase(sortOrder)) {
                        return ((Long) o1.getCount()).compareTo((Long) o2.getCount());
                    } else {
                        return ((Long) o2.getCount()).compareTo((Long) o1.getCount());
                    }
                }
            });
        } else {
            Collections.sort(groupByIdResponseList, new Comparator<GenericGroupByIdResponseEntry>() {
                @Override
                public int compare(GenericGroupByIdResponseEntry o1, GenericGroupByIdResponseEntry o2) {
                    if (Constants.ASC.equalsIgnoreCase(sortOrder)) {
                        return ((LinkedHashMap<String, String>) (o1.getFields())).get(sortField).compareToIgnoreCase(((LinkedHashMap<String, String>) (o2.getFields())).get(sortField));
                    } else {

                        return ((LinkedHashMap<String, String>) (o2.getFields())).get(sortField).compareToIgnoreCase(((LinkedHashMap<String, String>) (o1.getFields())).get(sortField));
                    }

                }
            });
        }
        return groupByIdResponseList;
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

    public ITAMGrpByResponse groupByOsName(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, ValidationException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticBiFieldGroupByResult elasticResult = itamAssetElasticSearchService.subGrpByForOSAndHW(customerUUID, userUUID, filterQuery, groupByList, startDate, endDate, false, GroupByType.COUNT.name(), GroupByType.COUNT.name(), limit, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsName from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);

        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        List<SubGroupByResponseEntry> subGroupByResponseEntries = elasticResult.getCount();

        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long processingStartTime = System.nanoTime();

        for (SubGroupByResponseEntry entry : subGroupByResponseEntries) {
            GenericGroupByIdResponseEntry currRespEntry = null;
            String id = (String) entry.getFields();
            if (Constants.UNKNOWN_ID.equals(id)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getCount(), "operatingSystem.category",
                        "operatingSystem.publisher",
                        "operatingSystem.name");
                groupByIdResponseList.add(currRespEntry);
            } else {
                SWProduct cachedSwProduct = null;
                Taxonomy cachedCategory = null;
                try {
                    cachedCategory = (Taxonomy) catalogArtifactCache.get(id, Taxonomy.class);
                    if (cachedCategory != null) {

                        String category = APIUtils.checkAndHandleNA(cachedCategory.getCategory());
                        List<SubGroupByResponseEntry> productEntries = entry.getSubFields();

                        if (!CollectionUtils.isNullOrEmpty(productEntries)) {
                            for (SubGroupByResponseEntry productEntry : productEntries) {
                                // TODO : Revisit
                                String productId = (String) productEntry.getFields();
                                cachedSwProduct = (SWProduct) catalogArtifactCache.get(productId, SWProduct.class);

                                if (cachedSwProduct != null) {

                                    String publisher = null;
                                    if (cachedSwProduct.getManufacturer() != null) {
                                        publisher = APIUtils.checkAndHandleNA(cachedSwProduct.getManufacturer().getName());
                                    }
                                    String osName = APIUtils.checkAndHandleNA(cachedSwProduct.getName());

                                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                                    currGroupByEntryFields.put("operatingSystem.category", category);
                                    currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                                    currGroupByEntryFields.put("operatingSystem.name", osName);
                                    long currGroupByEntryCount = productEntry.getCount();
                                    currRespEntry = new GenericGroupByIdResponseEntry();
                                    currRespEntry.setCount(currGroupByEntryCount);
                                    currRespEntry.setFields(currGroupByEntryFields);
                                    groupByIdResponseList.add(currRespEntry);
                                }
                            }
                        }
                    }
                } catch (ITAMCacheException e) {
                    //monitoringConfig.getRedisReadExceptionMeter().mark();
                    log.error("Error while reading software product or taxonomy details from catalog cache.");
                    throw e;
                }


            }
        }
        long processingTime = System.nanoTime() - processingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), processingTime);
        Instant cacheEndTime = Instant.now();
        log.info("Time taken to fetch asset data groupByOsName from Cache for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    private GenericGroupByIdResponseEntry buildUnknownGroupByEntry(long count, String... fieldNames) {
        GenericGroupByIdResponseEntry unknownResponseEntry = null;
        /*if (idFieldWithCountMap.containsKey(SchemaConstants.UNKNOWN_ID)) {*/
        unknownResponseEntry = new GenericGroupByIdResponseEntry();
        LinkedHashMap<String, String> currGroupByEntryFields = buildUnknownFields(fieldNames);

        unknownResponseEntry.setFields(currGroupByEntryFields);
        unknownResponseEntry.setCount(count);
        /*idFieldWithCountMap.remove(Constants.UNKNOWN_ID);*/
        /*}*/
        return unknownResponseEntry;
    }


    public ITAMGrpByResponse groupByOsMarketVersion(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsMarketVersion from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();
        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWMktVersion osMarketVerionResult = null;
            GenericGroupByIdResponseEntry currRespEntry = new GenericGroupByIdResponseEntry();
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "operatingSystem.category",
                        "operatingSystem.publisher",
                        "operatingSystem.name",
                        "operatingSystem.marketVersion");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {

                    osMarketVerionResult = (SWMktVersion) catalogArtifactCache.get(entry.getKey(), SWMktVersion.class);
                } catch (ITAMCacheException e) {
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    log.error("Error while reading OS market version details from catalog cache.");
                    throw e;
                }
                if (osMarketVerionResult != null) {

                    // From osMarketVerionResult, we want to extract Category name, Publisher name, OS Product name and OS Market Version and along with that append entry.getValue()
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = null;
                    if (osMarketVerionResult.getTaxonomy() != null) {
                        category = APIUtils.checkAndHandleNA(osMarketVerionResult.getTaxonomy().getCategory());
                    }
                    String publisher = null;
                    if (osMarketVerionResult.getManufacturer() != null) {
                        publisher = APIUtils.checkAndHandleNA(osMarketVerionResult.getManufacturer().getName());
                    }
                    String osName = null;
                    if (osMarketVerionResult.getProduct() != null) {
                        osName = APIUtils.checkAndHandleNA(osMarketVerionResult.getProduct().getName());
                    }
                    String osMarketVersion = APIUtils.checkAndHandleNA(osMarketVerionResult.getName());
                    currGroupByEntryFields.put("operatingSystem.category", category);
                    currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                    currGroupByEntryFields.put("operatingSystem.name", osName);
                    currGroupByEntryFields.put("operatingSystem.marketVersion", osMarketVersion);
                    long currGroupByEntryCount = entry.getValue();

                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsMarketVersion from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByOsVersion(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStatTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStatTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsVersion from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWVersion osVersionResult = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "operatingSystem.category",
                        "operatingSystem.publisher",
                        "operatingSystem.name",
                        "operatingSystem.marketVersion",
                        "operatingSystem.version");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    osVersionResult = (SWVersion) catalogArtifactCache.get(entry.getKey(), SWVersion.class);
                } catch (ITAMCacheException e) {
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    log.error("Error while reading OS version details from catalog cache.");
                    throw e;
                }
                if (osVersionResult != null) {

                    // From osVerionResult, we want to extract Category name, Publisher name, OS Product name, OS Market Version and OS Version and along with that append entry.getValue()
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = null;
                    if (osVersionResult.getTaxonomy() != null) {
                        category = APIUtils.checkAndHandleNA(osVersionResult.getTaxonomy().getCategory());
                    }
                    String publisher = null;
                    if (osVersionResult.getManufacturer() != null) {
                        publisher = APIUtils.checkAndHandleNA(osVersionResult.getManufacturer().getName());
                    }
                    String osName = null;
                    if (osVersionResult.getProduct() != null) {
                        osName = APIUtils.checkAndHandleNA(osVersionResult.getProduct().getName());
                    }
                    String osMarketVersion = null;
                    if (osVersionResult.getSwMktVersion() != null) {
                        osMarketVersion = APIUtils.checkAndHandleNA(osVersionResult.getSwMktVersion().getName());
                    }

                    String osVersion = APIUtils.checkAndHandleNA(osVersionResult.getName());
                    currGroupByEntryFields.put("operatingSystem.category", category);
                    currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                    currGroupByEntryFields.put("operatingSystem.name", osName);
                    currGroupByEntryFields.put("operatingSystem.marketVersion", osMarketVersion);
                    currGroupByEntryFields.put("operatingSystem.version", osVersion);
                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }

        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsVersion from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByOsEdition(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsEdition from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            SWEdition osEditionResult = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "operatingSystem.category",
                        "operatingSystem.publisher",
                        "operatingSystem.name",
                        "operatingSystem.edition");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    osEditionResult = (SWEdition) catalogArtifactCache.get(entry.getKey(), SWEdition.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading OS edition details from catalog cache.");

                    throw e;
                }
                if (osEditionResult != null) {

                    // From osEditionResult, we want to extract Category name, Publisher name, OS Product name and Edition and along with that append entry.getValue()
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = null;
                    if (osEditionResult.getTaxonomy() != null) {
                        category = APIUtils.checkAndHandleNA(osEditionResult.getTaxonomy().getCategory());
                    }
                    String publisher = null;
                    if (osEditionResult.getManufacturer() != null) {
                        publisher = APIUtils.checkAndHandleNA(osEditionResult.getManufacturer().getName());
                    }
                    String osName = null;
                    if (osEditionResult.getProduct() != null) {
                        osName = APIUtils.checkAndHandleNA(osEditionResult.getProduct().getName());
                    }
                    String osEdition = APIUtils.checkAndHandleNA(osEditionResult.getName());
                    currGroupByEntryFields.put("operatingSystem.category", category);
                    currGroupByEntryFields.put("operatingSystem.publisher", publisher);
                    currGroupByEntryFields.put("operatingSystem.name", osName);
                    currGroupByEntryFields.put("operatingSystem.edition", osEdition);
                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsEdition from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByOsCategory(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsCategory from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            Taxonomy taxonomy = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "operatingSystem.category"
                        , "operatingSystem.category1"
                        , "operatingSystem.category2");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    taxonomy = (Taxonomy) catalogArtifactCache.get(entry.getKey(), Taxonomy.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading OS taxonomy details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (taxonomy != null) {

                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = APIUtils.checkAndHandleNA(taxonomy.getCategory());
                    String level1 = APIUtils.checkAndHandleNA(taxonomy.getLevel1());
                    String level2 = APIUtils.checkAndHandleNA(taxonomy.getLevel2());

                    currGroupByEntryFields.put("operatingSystem.category", category);
                    currGroupByEntryFields.put("operatingSystem.category1", level1);
                    currGroupByEntryFields.put("operatingSystem.category2", level2);

                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsCategory from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    public ITAMGrpByResponse groupByOsPublisher(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsPublisher from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            Manufacturer publisher = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "operatingSystem.publisher");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    publisher = (Manufacturer) catalogArtifactCache.get(entry.getKey(), Manufacturer.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading OS publisher details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (publisher != null) {

                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String publisherName = APIUtils.checkAndHandleNA(publisher.getName());
                    currGroupByEntryFields.put("operatingSystem.publisher", publisherName);

                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }

        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByOsPublisher from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByHwPublisher(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwPublisher from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            Manufacturer publisher = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "hardware.manufacturer");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    publisher = (Manufacturer) catalogArtifactCache.get(entry.getKey(), Manufacturer.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading HW Manufacturer details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (publisher != null) {

                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String publisherName = APIUtils.checkAndHandleNA(publisher.getName());
                    currGroupByEntryFields.put("hardware.manufacturer", publisherName);

                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwPublisher from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    public ITAMGrpByResponse groupByHwCategory(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwCategory from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        itamGrpByResponse.setTotalCount(elasticResult.getTotalCount());
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            Taxonomy taxonomy = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped hw.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "hardware.category"
                        , "hardware.category1"
                        , "hardware.category2");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    taxonomy = (Taxonomy) catalogArtifactCache.get(entry.getKey(), Taxonomy.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading OS taxonomy details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (taxonomy != null) {

                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = APIUtils.checkAndHandleNA(taxonomy.getCategory());
                    String level1 = APIUtils.checkAndHandleNA(taxonomy.getLevel1());
                    String level2 = APIUtils.checkAndHandleNA(taxonomy.getLevel2());

                    currGroupByEntryFields.put("hardware.category", category);
                    currGroupByEntryFields.put("hardware.category1", level1);
                    currGroupByEntryFields.put("hardware.category2", level2);

                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }

        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElased = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwCategory from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElased + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }

    public ITAMGrpByResponse groupByHwProduct(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwProduct from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            HWProduct hwProductResult = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped os.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "hardware.category1",
                        "hardware.category2",
                        "hardware.manufacturer",
                        "hardware.product",
                        "hardware.category");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {
                    hwProductResult = (HWProduct) catalogArtifactCache.get(entry.getKey(), HWProduct.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading hardware product details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (hwProductResult != null) {

                    // From hwProductResult, we want to extract Category name, manufacturer and HW Product name and along with that append entry.getValue()
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = null;
                    String categoryLevel1 = null;
                    String categoryLevel2 = null;
                    if (hwProductResult.getTaxonomy() != null) {
                        category = APIUtils.checkAndHandleNA(hwProductResult.getTaxonomy().getCategory());
                        categoryLevel1 = APIUtils.checkAndHandleNA(hwProductResult.getTaxonomy().getLevel1());
                        categoryLevel2 = APIUtils.checkAndHandleNA(hwProductResult.getTaxonomy().getLevel2());
                    }
                    String manufacturer = null;
                    if (hwProductResult.getManufacturer() != null) {
                        manufacturer = APIUtils.checkAndHandleNA(hwProductResult.getManufacturer().getName());
                    }
                    String hwProductName = null;
                    if (hwProductResult.getName() != null) {
                        hwProductName = APIUtils.checkAndHandleNA(hwProductResult.getName());
                    }
                    currGroupByEntryFields.put("hardware.category1", categoryLevel1);
                    currGroupByEntryFields.put("hardware.category2", categoryLevel2);
                    currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                    currGroupByEntryFields.put("hardware.product", hwProductName);
                    currGroupByEntryFields.put("hardware.category", category);
                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwProduct from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByHwModel(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException {
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = itamAssetElasticSearchService.countQuery(customerUUID, userUUID, filterQuery, groupByList, limit, sort, null, startDate, endDate, false, true, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwModel from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();

        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);
        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        Map<String, Long> idFieldWithCountMap = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();

        Instant cacheStartTime = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();

        for (Map.Entry<String, Long> entry : idFieldWithCountMap.entrySet()) {
            HWModel hwModelResult = null;
            GenericGroupByIdResponseEntry currRespEntry = null;
            // Handle unmapped hw.
            if (entry.getKey().equalsIgnoreCase(Constants.UNKNOWN_ID)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getValue(), "hardware.category1",
                        "hardware.category2",
                        "hardware.manufacturer",
                        "hardware.product",
                        "hardware.model",
                        "hardware.category");
                groupByIdResponseList.add(currRespEntry);
            } else {
                try {

                    hwModelResult = (HWModel) catalogArtifactCache.get(entry.getKey(), HWModel.class);
                } catch (ITAMCacheException e) {
                    log.error(" Error while reading hardware model details from catalog cache.");
                    monitoringConfig.getCacheExceptionTagCounter().increment(String.valueOf(groupByList));
                    throw e;
                }
                if (hwModelResult != null) {

                    // From hwModelResult, we want to extract Category name, manufacturer, HW Product name and model and along with that append entry.getValue()
                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                    String category = null;
                    String categoryLevel1 = null;
                    String categoryLevel2 = null;
                    if (hwModelResult.getTaxonomy() != null) {
                        category = APIUtils.checkAndHandleNA(hwModelResult.getTaxonomy().getCategory());
                        categoryLevel1 = APIUtils.checkAndHandleNA(hwModelResult.getTaxonomy().getLevel1());
                        categoryLevel2 = APIUtils.checkAndHandleNA(hwModelResult.getTaxonomy().getLevel2());
                    }
                    String manufacturer = null;
                    if (hwModelResult.getManufacturer() != null) {
                        manufacturer = APIUtils.checkAndHandleNA(hwModelResult.getManufacturer().getName());
                    }
                    String hwProductName = null;
                    if (hwModelResult.getHwproduct() != null) {
                        hwProductName = APIUtils.checkAndHandleNA(hwModelResult.getHwproduct().getName());
                    }
                    String hwModel = APIUtils.checkAndHandleNA(hwModelResult.getName());
                    currGroupByEntryFields.put("hardware.category1", categoryLevel1);
                    currGroupByEntryFields.put("hardware.category", category);
                    currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                    currGroupByEntryFields.put("hardware.product", hwProductName);
                    currGroupByEntryFields.put("hardware.model", hwModel);
                    currGroupByEntryFields.put("hardware.category2", categoryLevel2);
                    long currGroupByEntryCount = entry.getValue();
                    currRespEntry = new GenericGroupByIdResponseEntry();
                    currRespEntry.setCount(currGroupByEntryCount);
                    currRespEntry.setFields(currGroupByEntryFields);
                    groupByIdResponseList.add(currRespEntry);
                }
            }
        }
        long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
        monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
        Instant cacheEndTime = Instant.now();
        long cacheTimeElapsed = Duration.between(cacheStartTime, cacheEndTime).toMillis();
        log.info("Time taken to fetch asset data groupByHwModel from cache for CustomerUUID : " + customerUUID + " is : " + cacheTimeElapsed + "ms.");
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);
        return itamGrpByResponse;
    }


    private String checkAndHandleNA(String value) {

        if (Constants.NA_ARTIFACT_VALUE.equals(value)) {
            value = Constants.EMPTY_ARTIFACT_VALUE;
        }
        return value;
    }


    // Retrieve asset details summary from cassandra
    public ITAMPSAssetDetailsAssetSummary getITAMPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException {

        ITAMPSAssetDetailsAssetSummary itampsAssetDetailAssetSummary = new ITAMPSAssetDetailsAssetSummary();

        log.info("Fetching asset details from cassandra.");
        // TODO: Get customerId from customerUUID
        //Long customerId = Long.parseLong(customerUUID);
        long cassProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsAssetSummary(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - cassProcessingStartTime;
        monitoringConfig.getAssetSummaryApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (psAssetDetails == null) {
            log.info("No PS asset details fetched from cassandra.");
        } else {
            // populate the header section of Asset Summary
            AssetSummaryHeaderSection headerSection = new AssetSummaryHeaderSection();
            PSAsset psAsset = psAssetDetails.getAsset();
            if (psAsset != null) {
                if (psAsset.getName() != null) {
                    headerSection.setHostName(psAssetDetails.getAsset().getName());
                } else {
                    headerSection.setHostName(psAssetDetails.getAsset().getAddress());
                }
            }
            PSOperatingSystem psOperatingSystem = psAssetDetails.getOperatingSystem();
            if (psOperatingSystem != null) {
                headerSection.setOsFullName(psOperatingSystem.getToken1());
                headerSection.setOsPublisher(psOperatingSystem.getPublisher());
                headerSection.setOsProduct(psOperatingSystem.getProduct());
                headerSection.setOsEdition(psOperatingSystem.getEdition());
                headerSection.setOsMarketVersion(psOperatingSystem.getMarketVersion());
                headerSection.setOsVersion(psOperatingSystem.getVersion());
                headerSection.setOsUpdate(psOperatingSystem.getUpdate());
                headerSection.setOsToken1(psOperatingSystem.getToken1());
                headerSection.setOsToken2(psOperatingSystem.getToken2());
                headerSection.setOsToken3(psOperatingSystem.getToken3());
            }
            PSHardware psHw = psAssetDetails.getHardware();
            if (psHw != null) {
                headerSection.setHwFullName(psHw.getFullName());
                headerSection.setHwProduct(psHw.getProduct());
                headerSection.setHwManufacturer(psHw.getManufacturer());
                headerSection.setHwModel(psHw.getModel());
                headerSection.setHwToken1(psHw.getToken1());
                headerSection.setHwToken2(psHw.getToken2());
                headerSection.setHwToken3(psHw.getToken3());
            }

            AssetSummaryIdentificationSection identificationSection = new AssetSummaryIdentificationSection();
            identificationSection.setAssetId(psAssetDetails.getAssetUUID());

            if (psAsset != null) {
                String address = psAsset.getAddress();
                headerSection.setIpAddress(address);
                // read first ipv4 and ipv6 address from interfaces list
                if (!CollectionUtils.isNullOrEmpty(psAssetDetails.getInterfaces())) {
                    boolean ipv4Found = false;
                    boolean ipv6Found = false;
                    for (PSInterface i : psAssetDetails.getInterfaces()) {
                        if (!CollectionUtils.isNullOrEmpty(i.getAddress())) {

                            for (String addr : i.getAddress()) {
                                try {
                                    if (isIpv4(addr) && !ipv4Found) {
                                        identificationSection.setIpv4Address(addr);
                                        ipv4Found = true;
                                    } else if (isIpv6(addr) && !ipv6Found) {
                                        identificationSection.setIpv6Address(addr);
                                        ipv6Found = true;
                                    }
                                    if (ipv4Found && ipv6Found) {
                                        break;
                                    }
                                } catch (UnknownHostException | SecurityException e) {
                                    log.error("Error while determining type of IP address : [{}]", addr, e);
                                }
                            }

                        }

                        if (i.getIsActive() != null) {
                            identificationSection.setActive(i.getIsActive());
                        } else {
                            identificationSection.setActive(true);
                        }

                        if (i.getInactiveTimestamp() != null) {
                            identificationSection.setInactiveTimestamp(i.getInactiveTimestamp());

                        }

                    }
                }

                String hostName = psAsset.getHostName();
                identificationSection.setHostName(hostName);
                identificationSection.setFqdn(psAsset.getFqdn());
                identificationSection.setMacAddress(psAsset.getMacAddress());
                identificationSection.setNetbiosName(psAsset.getNetbiosName());
                identificationSection.setAssetId(psAssetDetails.getAssetUUID());
            }

            AssetSummaryActivitySection assetSummaryActivitySection = new AssetSummaryActivitySection();
            PSInventory inventory = psAssetDetails.getInventory();
            assetSummaryActivitySection.setCreatedOn(inventory != null ? inventory.getCreated() : null);
            assetSummaryActivitySection.setLastCheckedIn(inventory != null ? inventory.getLastUpdated() : null);
            if (psAsset != null) {
                // assetSummaryActivitySection.setLastSystemBoot(psAsset.getLastBoot());
                assetSummaryActivitySection.setLastUserLogin(psAsset.getLastLoggedOnUser());
            }

            //setting tags related object for api response
            List<TagInfo> tagInfos = new ArrayList<>();
            if (psAssetDetails.getTagIds() != null) {


                Set<Long> tgids = psAssetDetails.getTagIds();
                if (!tgids.isEmpty()) {

                    Set<String> tgIdsString = tgids.stream().map(tgid -> Long.toString(tgid)).collect(Collectors.toSet());
                    List<String> rawTagData = tagCache.getMultiple(tgIdsString);

                    if (rawTagData != null && !rawTagData.isEmpty()) {
                        for (String tagDataString : rawTagData) {
                            try {
                                if (tagDataString != null) {
                                    TagDto tagDto = objectMapper.readValue(tagDataString, TagDto.class);
                                    if (tagDto != null) {
                                        TagInfo tagInfo = new TagInfo();
                                        tagInfo.setTagId(tagDto.getTagId());
                                        tagInfo.setTagName(tagDto.getName());
                                        tagInfo.setBackgroundColor(tagDto.getBackgroundColor());
                                        tagInfo.setForegroundColor(tagDto.getForegroundColor());
                                        tagInfos.add(tagInfo);
                                    }
                                }

                            } catch (Exception e) {
                                log.info("Error while getting tag data from cache for tagids [{}]", tgIdsString);

                            }
                        }
                    }

                }
            }


            itampsAssetDetailAssetSummary.setTagInfos(tagInfos);
            itampsAssetDetailAssetSummary.setHeaderSection(headerSection);
            itampsAssetDetailAssetSummary.setIdentificationSection(identificationSection);
            itampsAssetDetailAssetSummary.setActivitySection(assetSummaryActivitySection);
        }

        return itampsAssetDetailAssetSummary;
    }

    /**
     * Determine if the address is ipv4 or ipv6
     *
     * @param address
     * @return
     * @throws UnknownHostException
     */
    private boolean isIpv4(String address) throws UnknownHostException {
        if (address != null) {
            InetAddress addressTmp = InetAddress.getByName(address);
            if (addressTmp instanceof Inet4Address) {
                return true;
            } else if (addressTmp instanceof Inet6Address) {
                return false;
            }
        }
        return false;
    }

    /**
     * Determine if the address is ipv4 or ipv6
     *
     * @param address
     * @return
     * @throws UnknownHostException
     */
    private boolean isIpv6(String address) throws UnknownHostException {
        if (address != null) {
            InetAddress addressTmp = InetAddress.getByName(address);
            if (addressTmp instanceof Inet6Address) {
                return true;
            }
        }
        return false;
    }


    // Retrieve asset details system information from cassandra
    public ITAMPSAssetDetailsSystemInformation getITAMPSAssetDetailsSystemInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException {

        ITAMPSAssetDetailsSystemInformation itampsAssetDetailsSystemInformation = new ITAMPSAssetDetailsSystemInformation();

        log.info("Fetching asset details system information from cassandra.");
        // TODO: Get customerId from customerUUID
        //Long customerId = Long.parseLong(customerUUID);
        long cassProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsSystemInformation(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - cassProcessingStartTime;
        monitoringConfig.getSystemInformationApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (psAssetDetails == null) {
            log.info("No PS asset details system information fetched from cassandra.");
        } else {
            // populate the specification section of System Information
            SystemInformationOSSpecSection systemInformationOSSpecSection = new SystemInformationOSSpecSection();
            PSOperatingSystem psOperatingSystem = psAssetDetails.getOperatingSystem();
            if (psOperatingSystem != null) {
                systemInformationOSSpecSection.setOsCategory(psOperatingSystem.getCategory());
                systemInformationOSSpecSection.setOsPublisher(psOperatingSystem.getPublisher());
                systemInformationOSSpecSection.setOsName(psOperatingSystem.getToken1());
                systemInformationOSSpecSection.setOsUpdate(psOperatingSystem.getUpdate());
                systemInformationOSSpecSection.setOsFullName(psOperatingSystem.getFullName());
                systemInformationOSSpecSection.setOsToken1(psOperatingSystem.getToken1());
                systemInformationOSSpecSection.setOsToken2(psOperatingSystem.getToken2());
                systemInformationOSSpecSection.setOsToken3(psOperatingSystem.getToken3());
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
            PSHardware psHw = psAssetDetails.getHardware();
            if (psHw != null) {
                systemInformationHWSpecSection.setHwCategory(psHw.getCategory());
                systemInformationHWSpecSection.setHwManufacturer(psHw.getManufacturer());
                systemInformationHWSpecSection.setHwProduct(psHw.getProduct());
                systemInformationHWSpecSection.setHwModel(psHw.getModel());
                systemInformationHWSpecSection.setHwFullName(psHw.getFullName());
                systemInformationHWSpecSection.setHwToken1(psHw.getToken1());
                systemInformationHWSpecSection.setHwToken2(psHw.getToken2());
                systemInformationHWSpecSection.setHwToken3(psHw.getToken3());
                Confidence hwConfidence = psHw.getConfidence();
                if (hwConfidence != null) {
                    if (hwConfidence.getLevel() != null) {
                        systemInformationHWSpecSection.setConfidenceLevel(hwConfidence.getLevel().name());
                    }
                    systemInformationHWSpecSection.setConfidencePercentage(hwConfidence.getPercentage());
                }
            }
            itampsAssetDetailsSystemInformation.setHwSpecSection(systemInformationHWSpecSection);

            List<SystemInformationUser> systemInformationUserList = new ArrayList<SystemInformationUser>();
            Set<AssetStringAttribute> userSet = psAssetDetails.getUsers();
            if (userSet != null) {
                for (AssetStringAttribute currUser : userSet) {
                    SystemInformationUser systemInformationUser = new SystemInformationUser();
                    systemInformationUser.setUserName(currUser.getValue());
                    systemInformationUser.setDetectedOn(currUser.getTimestamp());
                    systemInformationUserList.add(systemInformationUser);
                }
            }

            itampsAssetDetailsSystemInformation.setUsersSectionList(systemInformationUserList);
        }
        return itampsAssetDetailsSystemInformation;
    }


    // Retrieve asset details network information from cassandra
    public ITAMPSAssetDetailsNetworkInformation getITAMPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException {

        ITAMPSAssetDetailsNetworkInformation itampsAssetDetailsNetworkInformation = new ITAMPSAssetDetailsNetworkInformation();

        log.info("Fetching asset details network information from cassandra.");
        long cassProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetDetailsNetworkInformation(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - cassProcessingStartTime;
        monitoringConfig.getNetworkInformationApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (psAssetDetails == null) {
            log.info("No PS asset details network information fetched from cassandra.");
        } else {
            List<NetworkInformationInterface> networkInformationInterfaceList = new ArrayList<NetworkInformationInterface>();

            if (psAssetDetails.getInterfaces() != null) {
                Set<PSInterface> interfacesSet = psAssetDetails.getInterfaces();
                for (PSInterface currInterface : interfacesSet) {
                    if (!(currInterface.getAddress().equals("External"))) {
                        NetworkInformationInterface networkInformationInterface = new NetworkInformationInterface();
                        boolean isIpv4Found = false;
                        boolean isIpv6Found = false;

                        if (currInterface.getIsActive() != null) {
                            networkInformationInterface.setActive(currInterface.getIsActive());
                        } else {
                            networkInformationInterface.setActive(true);
                        }
                        if (currInterface.getInactiveTimestamp() != null) {
                            networkInformationInterface.setInactiveTimestamp(currInterface.getInactiveTimestamp());
                        }

                        if (currInterface.getReleasedAddress() != null) {
                            networkInformationInterface.setReleasedIpAddresses(currInterface.getReleasedAddress());
                        }

                        String currMacAddress = currInterface.getMacAddress();
                        networkInformationInterface.setMacAddress(currMacAddress);

                        Map<String, AddressTuple> addressTupleMap = new HashMap<>();
                        AddressTuple ipv4Tuple = null;
                        AddressTuple ipv6Tuple = null;
                        if (currInterface != null) {
                            ipv4Tuple = currInterface.getCurrentAddressIpV4();
                            ipv6Tuple = currInterface.getCurrentAddressIpV6();
                            addressTupleMap = currInterface.getPreviousAddresses();
                        }

                        List<IpAddressHistory> ipAddressHistoryList = new ArrayList<>();
                        if (addressTupleMap != null) {
                            for (Map.Entry<String, AddressTuple> entry : addressTupleMap.entrySet()) {
                                AddressTuple addressTuple = entry.getValue();
                                IpAddressHistory ipAddressHistory = new IpAddressHistory();
                                if(addressTuple != null) {
                                    ipAddressHistory.setFirstSeen(addressTuple.getFirstSeen());
                                    ipAddressHistory.setLastSeen(addressTuple.getLastSeen());
                                    ipAddressHistory.setIpAddress(addressTuple.getAddress());
                                    ipAddressHistory.setGatewayIp(addressTuple.getGatewayIp());
                                }

                                ipAddressHistoryList.add(ipAddressHistory);
                            }
                            // for sorting ipAddressHistoryList
                            Collections.sort(ipAddressHistoryList, new IpAddressHistoryLastSeenComparator());

                        }

                        if(ipv4Tuple != null && ipv4Tuple.getDnsServer() != null) {
                            networkInformationInterface.setDnsServer(ipv4Tuple.getDnsServer());
                        }else if(ipv6Tuple != null && ipv6Tuple.getDnsServer() != null){
                            networkInformationInterface.setDnsServer(ipv6Tuple.getDnsServer());
                        }
                        if ((ipv4Tuple != null && ipv4Tuple.getLastSeen() != null) && (ipv6Tuple != null && ipv6Tuple.getLastSeen() != null)) {
                            networkInformationInterface.setLastSeen(ipv4Tuple.getLastSeen() > ipv6Tuple.getLastSeen() ? ipv4Tuple.getLastSeen() : ipv6Tuple.getLastSeen());

                        } else if (ipv4Tuple != null && ipv4Tuple.getLastSeen() != null) {
                            networkInformationInterface.setLastSeen(ipv4Tuple.getLastSeen());
                        } else if (ipv6Tuple != null && ipv6Tuple.getLastSeen() != null) {
                            networkInformationInterface.setLastSeen(ipv6Tuple.getLastSeen());
                        }
                        // if ipv4 adn ipv6 both are null then set ipv4 and ipv6 from previous address field for keep it backward compatible

                        if (ipv6Tuple != null && ipv6Tuple.getAddress() != null ) {
                            networkInformationInterface.setIpv6Address(ipv6Tuple.getAddress());
                            isIpv6Found = true;
                        }
                        if (ipv4Tuple != null && ipv4Tuple.getAddress() != null) {
                            networkInformationInterface.setIpv4Address(ipv4Tuple.getAddress());
                            isIpv4Found = true;
                        }
                        //TODO This can be removed after 1.3 since it will be taken care in mapper side.
                        if (!isIpv4Found  && ! isIpv6Found) {
                            for (String address : currInterface.getAddress()) {
                                try {
                                    if (isIpv4(address) ) {
                                        networkInformationInterface.setIpv4Address(address);
                                    } else if (isIpv6(address)) {
                                        networkInformationInterface.setIpv6Address(address);
                                    }
                                } catch (UnknownHostException e) {
                                    log.error("Error while determining type of IP address : [{}]", address, e);
                                }
                            }
                        }

                        networkInformationInterface.getIpAddressHistoryList().addAll(ipAddressHistoryList);
                        if(currInterface != null) {
                            networkInformationInterface.setManufacturer(currInterface.getManufacturer());
                        }
                        if(currInterface != null) {
                            networkInformationInterface.setMacIntroDate(currInterface.getMacIntroDate());
                        }
                        if(ipv4Tuple != null) {
                            networkInformationInterface.getGatewayIp().addAll(ipv4Tuple.getGatewayIp());
                        }
                        if(ipv6Tuple != null) {
                            networkInformationInterface.getGatewayIp().addAll(ipv6Tuple.getGatewayIp());
                        }

                        PSInventory psInventory = psAssetDetails.getInventory();
                        if(psInventory != null){
                            networkInformationInterface.setScannerName(psInventory.getScannerName());
                        }

                        //Set<PSInterface> interfaces = psAssetDetails.getInterfaces();
                        //currInterface.

                        networkInformationInterfaceList.add(networkInformationInterface);

                    }
                }
            }

            itampsAssetDetailsNetworkInformation.setNetworkInformationInterfaceList(networkInformationInterfaceList);
        }


        return itampsAssetDetailsNetworkInformation;
    }


    // Retrieve asset details open ports from cassandra
    public ITAMPSAssetDetailsOpenPorts getITAMPSAssetDetailsOpenPorts(String customerUUID, String filter, String assetUUID, String sort, int pageNumber, int pageSize) throws ITAMDatabaseException {

        ITAMPSAssetDetailsOpenPorts itampsAssetDetailsOpenPorts = new ITAMPSAssetDetailsOpenPorts();
        long esProcessingStartTimer = System.nanoTime();
        try {

            elasticSearchService.isValidQQLFilter(filter);
            Instant esInnerHitsStartTime = Instant.now();

            log.info("Fetching asset details open ports from elasticsearch.");
            // TODO: Get customerId from customerUUID
            List<String> filterQueryList = new ArrayList<>();
            filterQueryList.add("customerUUID:`" + customerUUID + "` AND assetUUID :`" + assetUUID + "`");
            filterQueryList.add(AbstractElasticService.replaceOpenPortsSummaryTokens(filter));
            log.debug("Search filter to be sent to QQL : [{}]", filterQueryList);

            String searchIndexName = assetESUtils.getIndexNameForCustomer(customerUUID);
            IndexSearchKey mappingIndex = esConfig.getIndexKeyFromType(esConfig.getEsPSAssetDocumentType());
            List<ElasticInnerHitsResult> innerHits = innerHitsService.executeInnerHitsQuery(filterQueryList, "openPorts", sort, pageNumber, pageSize, esConfig.getEsPSAssetDocumentType(), null, mappingIndex, CollectionUtils.getArray(searchIndexName));

            if (!CollectionUtils.isNullOrEmpty(innerHits)) {
                List<DestinationPort> ports = new ArrayList<>();
                for (ElasticInnerHitsResult result : innerHits) {
                    for (ElasticInnerHitsResult innerResult : result.getInnerHits()) {
                        DestinationPort port = objectMapper.convertValue(innerResult.getSource(), DestinationPort.class);

                        long currentMillis = System.currentTimeMillis();
                        long millis10DaysBack = currentMillis - (10 * 24 * 60 * 60 * 1000);
                        ElasticResult portLastDetected = trafficESServiceV2.openPortMaxTSFromTraffic(customerUUID, assetUUID, filter, Long.toString(millis10DaysBack), Long.toString(currentMillis), port);
                        if (portLastDetected.getGenericCount().get("timestamp") != null) {
                            port.setDetectedOn(Long.parseLong((String) portLastDetected.getGenericCount().get("timestamp")));
                        }
                        ports.add(port);
                    }
                /* We read total hist from outer result as this is the one that corresponds to an
                 an asset and not the inner hits.
                 In this case, there would be only one outer innerHistResult as there is only one asset in question.
                 */
                    itampsAssetDetailsOpenPorts.setTotalCount(result.getTotalHits());
                }
                itampsAssetDetailsOpenPorts.setOpenPortList(ports);
            } else {
                log.info("No PS asset details open ports found.");
            }


            Instant esInnerHitsEndTime = Instant.now();
            long esInnerHitsTimeElapsed = Duration.between(esInnerHitsStartTime, esInnerHitsEndTime).toMillis();
            log.info("Time taken to fetch asset data Open Posts from ES for CustomerUUID : " + customerUUID + " is : " + esInnerHitsTimeElapsed + "ms.");
        } catch (Exception e) {
            log.error("Error occurred while fetching the openport details for customer [{}] is ", customerUUID, e);
            throw e;
        }finally {
            long esProcessingTime = System.nanoTime() - esProcessingStartTimer;
            monitoringConfig.getInnerHitEsProcessingTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
        }
        return itampsAssetDetailsOpenPorts;
    }


    // Retrieve asset details traffic summary from cassandra
    public Map<String, List<List>> getITAMPSAssetDetailsTrafficVolume(String customerUUID, String assetUUID, String filter, String dateField, List<String> groupByList, String interval, String startTS, String endTS) throws ITAMDatabaseException {

        List<String> assetUUIDs = readMergeHistoryForAsset(customerUUID, assetUUID);
        // Add active leAssetId
        assetUUIDs.add(assetUUID);

        Instant esStartTime = Instant.now();

        long esProcessingStartTime = System.nanoTime();
        ElasticResult elasticResult = trafficESServiceV2.trafficVolume(customerUUID, assetUUIDs, filter, dateField, groupByList, interval, startTS, endTS);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch traffic volume from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");
        // Map<String, List<List>> trafficVolume = parseIngressAndEgress(elasticResult.getData());
        Map<String, List<List>> trafficVolume = parseIngressAndEgressV2((TrafficSearchResponse) elasticResult);
        return trafficVolume;
    }

    private Map<String, List<List>> parseIngressAndEgress(LinkedList<Map<String, Object>> data) {
        Map<String, List<List>> trafficVolumeLists = new HashMap<>();
        List<TrafficVolume> parsedTrafficVolumeList = new ArrayList<>();
        if (!CollectionUtils.isNullOrEmpty(data)) {
            for (Map<String, Object> doc : data) {
                TrafficVolume trafficVolume = objectMapper.convertValue(doc, TrafficVolume.class);
                parsedTrafficVolumeList.add(trafficVolume);
            }
        }

        List<List> ingressList = new ArrayList<>();
        List<List> egressList = new ArrayList<>();

        for (TrafficVolume trafficVolume : parsedTrafficVolumeList) {

            ingressList.add(new ArrayList() {{
                add(trafficVolume.getStartTime());
                add(trafficVolume.getRxBytes());
            }});

            egressList.add(new ArrayList() {{
                add(trafficVolume.getStartTime());
                add(trafficVolume.getTxBytes());
            }});
        }

        trafficVolumeLists.put("rxBytes", ingressList);
        trafficVolumeLists.put("txBytes", egressList);

        return trafficVolumeLists;
    }

    private Map<String, List<List>> parseIngressAndEgressV2(TrafficSearchResponse searchResponse) {
        Map<String, List<List>> trafficVolumeLists = new HashMap<>();
        List<TrafficVolume> parsedTrafficVolumeList = new ArrayList<>();
        List<List> ingressList = new ArrayList<>();
        List<List> egressList = new ArrayList<>();
        if (searchResponse.getSearchHits() != null) {

            if (!ArrayUtils.isEmpty(searchResponse.getSearchHits().getHits())) {
                SearchHit[] searchHits = searchResponse.getSearchHits().getHits();
                for (SearchHit searchHit : searchHits) {
                    if (searchHit.getMatchedQueries() != null && searchHit.getMatchedQueries().length > 0) {//this would always be source/destination
                        Object doc = searchHit.getSourceAsMap();
                        TrafficVolume trafficVolume = objectMapper.convertValue(doc, TrafficVolume.class);
                        if (Arrays.asList(searchHit.getMatchedQueries()).contains(Constants.SOURCE_ASSET_QUERY)) {
                            ingressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getRxBytes());
                            }});
                            egressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getTxBytes());
                            }});
                        } else if (Arrays.asList(searchHit.getMatchedQueries()).contains(Constants.DESTINATION_ASSET_QUERY)) {
//                            TrafficESUtilsV2.swapTrafficVolume(trafficVolume);
                            ingressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getTxBytes());
                            }});
                            egressList.add(new ArrayList() {{
                                add(trafficVolume.getStartTime());
                                add(trafficVolume.getRxBytes());
                            }});
                        }
                    }
                }
            }
        }
        trafficVolumeLists.put("rxBytes", ingressList);
        trafficVolumeLists.put("txBytes", egressList);

        return trafficVolumeLists;
    }

    /**
     * @param customerUUID
     * @param assetUUID
     * @param filter
     * @param startTS
     * @param endTS
     * @return
     * @throws ITAMDatabaseException *
     */
    public List<GenericGroupByIdResponseEntry> trafficTable(String customerUUID, String assetUUID, String filter, String startTS, String endTS) throws ITAMDatabaseException {
        List<String> assetUUIDs = readMergeHistoryForAsset(customerUUID, assetUUID);
        // Add active assetUUID
        assetUUIDs.add(assetUUID);
        Instant esStartTime = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        List<GenericGroupByIdResponseEntry> responseEntries = trafficESServiceV2.trafficTable(customerUUID, assetUUIDs, filter, startTS, endTS);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTimeForTrafficTableTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
        Instant esEndTime = Instant.now();
        long esTimeElapsed = Duration.between(esStartTime, esEndTime).toMillis();
        log.info("Time taken to fetch traffic Table from ES for CustomerUUID : " + customerUUID + " is : " + esTimeElapsed + "ms.");

        return responseEntries;
    }

    private List<String> readMergeHistoryForAsset(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        List<String> assetUUIDs = new ArrayList<>();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getPSAssetMergeHistory(customerUUID, assetUUID);
        if (psAssetDetails != null) {
            if (psAssetDetails.getAssetMergeHistory() != null) {
                for (AssetMerge assetMerge : psAssetDetails.getAssetMergeHistory()) {
                    assetUUIDs.add(assetMerge.getAssetUUID());
                }
            }
        }
        return assetUUIDs;
    }


    public ElasticResult countQueryForDiffAggTypes(String customerId, String assetUUID, String filterQuery, List<String> groupByList, String startTs, String endTs) throws ITAMDatabaseException {
        List<String> assetUUIDs = readMergeHistoryForAsset(customerId, assetUUID);
        assetUUIDs.add(assetUUID);
        List<GroupByQuery> grpQueryList = new ArrayList<>();
        for (String grp : groupByList) {
            GroupByQuery query = new GroupByQuery();
            //TODO NEW LIBRARY CHANGES FOR COMPATIBILITY NEED TO VERIFY
            List<GroupByQuery.GroupByField> groupByQueryList = new ArrayList<>();
            GroupByQuery.GroupByField queryGField = new GroupByQuery.GroupByField();
            queryGField.setFieldName(grp);
            GroupByQuery.GroupOperation sum =  GroupByQuery.GroupOperation.SUM;
            queryGField.setGroupOperation(sum);
            groupByQueryList.add(queryGField);
            query.setGroupByFields(groupByQueryList);
            grpQueryList.add(query);
        }
        return trafficESServiceV2.countQueryForDiffAggTypes(customerId, assetUUIDs, filterQuery, grpQueryList, startTs, endTs);

    }

    /**
     * TODO : Set vs list, order, total no. of scanners
     *
     * @param customerUUID
     * @param assetUUID
     * @return
     */
    public List<PassiveScannerListResponseEntry> getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        Set<ScannerInfo> scanners = new HashSet<>();
        List<PassiveScannerListResponseEntry> passiveScannerEntries = new ArrayList<>();
        long esProcessingStartTime = System.nanoTime();
        AssetDetails psAssetDetails = itamPSAssetCassandraService.getAssetScannerDetails(customerUUID, assetUUID);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getPassiveScannerApiCassTimer().record(esProcessingTime, TimeUnit.NANOSECONDS);
        // Note : ITAM-1090 : When the API is called for the managed asset's scanner details which is never scanner through passive scanner
        // Note continued : we return.
        if (psAssetDetails == null) {
            log.error("Asset with assetUUID [{}] and custUUID [{}] not found in cassandra.", assetUUID, customerUUID);
            return passiveScannerEntries;
        }
        if (CollectionUtils.isNullOrEmpty(psAssetDetails.getAssetMigrateHistory())) {
            log.debug("Passive Scanner details is not available for Asset with assetUUID [{}] and customerUUID [{}].", assetUUID, customerUUID);
            return passiveScannerEntries;
        }

        for (AssetMigrate assetMigrate : psAssetDetails.getAssetMigrateHistory()) {
            ScannerInfo scannerInfo = new ScannerInfo();
            scannerInfo.setId(assetMigrate.getLeId());
            scannerInfo.setName(assetMigrate.getScannerName());
            scannerInfo.setLocation(assetMigrate.getLocation());
            scannerInfo.setFirstSeen(assetMigrate.getFirstSeen());
            scannerInfo.setLastSeen(assetMigrate.getLastSeen());
            //TODO
                /*//"-" has been put if asset has address and mac null. so for 1.3.0 CA pod. passive sensor tab was breaking due to
                check was missin on ui. so provided alternative fix need o remove from future releases.*/
            scannerInfo.setMacAddress(assetMigrate.getMacAddress() != null ? assetMigrate.getMacAddress() : "-");
            AddressTuple addressTuple = assetMigrate.getAddress();
            if (addressTuple != null) {
                scannerInfo.setAddress(addressTuple.getAddress() != null ? addressTuple.getAddress() : "-");
            } else {
                scannerInfo.setAddress("-");
            }

            Map<String, AddressTuple> addressTupleMap = assetMigrate.getPreviousAddresses();

            List<IpAddressHistory> ipAddrHistoryList = new ArrayList<>();
            if (addressTupleMap != null) {
                for (Map.Entry<String, AddressTuple> entry : addressTupleMap.entrySet()) {
                    AddressTuple addressTupleVal = entry.getValue();
                    IpAddressHistory ipAddressHistory = new IpAddressHistory();
                    if (addressTupleVal != null) {
                        ipAddressHistory.setFirstSeen(addressTupleVal.getFirstSeen());
                        ipAddressHistory.setLastSeen(addressTupleVal.getLastSeen());
                        ipAddressHistory.setIpAddress(addressTupleVal.getAddress() != null ? addressTupleVal.getAddress() : "-");
                        ipAddressHistory.setGatewayIp(addressTupleVal.getGatewayIp());
                    } else {
                        ipAddressHistory.setIpAddress("-");
                    }

                    ipAddrHistoryList.add(ipAddressHistory);
                }
            }

            //Sorting the ipAddressHistoryList
            Collections.sort(ipAddrHistoryList, new IpAddressHistoryLastSeenComparator());

            scannerInfo.getIpAddressHistoryList().addAll(ipAddrHistoryList);

            scanners.add(scannerInfo);
        }


        Map<ScannerInfo, List<ScannerInfo>> scannerMap = new LinkedHashMap<>();

        // Get the list of distict scanners. Scanner is identified by its id.
        Set<ScannerInfo> distinctScanners = new HashSet<>();
        for (ScannerInfo scannerInfo : scanners) {
            distinctScanners.add(scannerInfo);
        }

        for (ScannerInfo scanner : distinctScanners) {
            List<ScannerInfo> listForAScanner = new ArrayList<>();
            for (ScannerInfo scannerInfo : scanners) {
                if (scannerInfo.equals(scanner)) {
                    listForAScanner.add(scannerInfo);
                }
            }

            scannerMap.put(scanner, listForAScanner.stream().sorted(new ScannerInfo.ScannerLastSeenComparator()).collect(Collectors.toList()));
        }

        scannerMap = scannerMap.entrySet().stream().sorted(Map.Entry.comparingByKey(new ScannerInfo.ScannerLastSeenComparator())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                (oldValue, newValue) -> oldValue, LinkedHashMap::new));

        // Build response.
        if (!scannerMap.isEmpty()) {
            for (Map.Entry<ScannerInfo, List<ScannerInfo>> mapEntry : scannerMap.entrySet()) {
                PassiveScannerListResponseEntry finalScannerEntry = new PassiveScannerListResponseEntry();
                finalScannerEntry.setScannerInfo(mapEntry.getKey());
                finalScannerEntry.setScannerHistory(mapEntry.getValue());
                passiveScannerEntries.add(finalScannerEntry);
            }
        }
        return passiveScannerEntries;
    }

    public CapsAgentResponse getCapsDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        CapsAgentResponse capsAgentResponse = null;
        long startTime = System.nanoTime();
        AssetDetails assetDetails = itamPSAssetCassandraService.getAssetDetailsForCAPS(customerUUID, assetUUID);
        long cassProcessingTime = System.nanoTime() - startTime;
        monitoringConfig.getCapsApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
        if (assetDetails == null) {
            log.error("Asset with assetUUID [{}] and customerUUID [{}] not found in cassandra.", assetUUID, customerUUID);
            return capsAgentResponse;
        }
        if(CollectionUtils.isNullOrEmpty(assetDetails.getCapsAssetMigrateHistory())) {
            log.debug("CAPS agent details is not available for Asset with assetUUID [{}] and customerUUID [{}].", assetUUID, customerUUID);
            return capsAgentResponse;
        }
        capsAgentResponse = new CapsAgentResponse();
        if (!CollectionUtils.isNullOrEmpty(assetDetails.getCapsAssetMigrateHistory())) {
            CapsAssetMigrate assetMigrate = assetDetails.getCapsAssetMigrateHistory().stream().findFirst().get();

            String agentUuid = assetMigrate.getAgentUuid();
            capsAgentResponse.setAgentUuid(agentUuid);
            capsAgentResponse.setFirstSeen(assetMigrate.getFirstSeen());
            capsAgentResponse.setLastSeen(assetMigrate.getLastSeen());
            capsAgentResponse.setMacAddress(assetMigrate.getMacAddress() != null ? assetMigrate.getMacAddress() : "-");
            AddressTuple addressTuple = assetMigrate.getAddress();
            capsAgentResponse.setAddress(null != addressTuple && addressTuple.getAddress() != null ? addressTuple.getAddress() : "-");


            GRCAssetDetails agentDetails = assetRepository.getAssetInfo(agentUuid);
            if (null != agentDetails) {
                capsAgentResponse.setName(agentDetails.getHostname());
                capsAgentResponse.setGeographicalIP(agentDetails.getIpAddress());
                capsAgentResponse.setLastCheckedInDate(agentDetails.getLastCheckedIn().toString());
            }
        }

        return capsAgentResponse;
    }
    public ITAMGrpByResponse groupByHwProductTwoLevel(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException, ValidationException {
        //for logging the time taken for count query
        Instant startTimeForES = Instant.now();
        //For tracking the data fetching time
        long esProcessingStartTime = System.nanoTime();
        ElasticBiFieldGroupByResult elasticResult = itamAssetElasticSearchService.subGrpByForOSAndHW(customerUUID, userUUID, filterQuery, groupByList, startDate, endDate, false, GroupByType.COUNT.name(), GroupByType.COUNT.name(), limit, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant finishTimeForES = Instant.now();
        long timeElapsedForES = Duration.between(startTimeForES, finishTimeForES).toMillis();
        log.info("Time taken to fetch asset data groupByHwProductTwoLevel from ES for CustomerUUID : " + customerUUID + " is : " + timeElapsedForES + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);

        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        List<SubGroupByResponseEntry> subGroupByResponseEntries = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        //for logging the time taken for count query
        Instant startTimeForCache = Instant.now();
        //For tracking the data fetching time
        long cacheProcessingStartTime = System.nanoTime();
        for (SubGroupByResponseEntry entry : subGroupByResponseEntries) {
            GenericGroupByIdResponseEntry currRespEntry = null;
            String id = (String) entry.getFields();
            if (Constants.UNKNOWN_ID.equals(id)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getCount(), "hardware.category1",
                        "hardware.category2",
                        "hardware.manufacturer",
                        "hardware.product",
                        "hardware.category");
                groupByIdResponseList.add(currRespEntry);
            } else {
                HWProduct cachedHwProduct = null;
                Taxonomy cachedCategory = null;
                try {
                    cachedCategory = (Taxonomy) catalogArtifactCache.get(id, Taxonomy.class);
                    if (cachedCategory != null) {

                        String category = APIUtils.checkAndHandleNA(cachedCategory.getCategory());
                        String categoryLevel1 = APIUtils.checkAndHandleNA(cachedCategory.getLevel1());
                        String categoryLevel2 = APIUtils.checkAndHandleNA(cachedCategory.getLevel2());

                        List<SubGroupByResponseEntry> productEntries = entry.getSubFields();

                        if (!CollectionUtils.isNullOrEmpty(productEntries)) {
                            for (SubGroupByResponseEntry productEntry : productEntries) {
                                // TODO : Revisit
                                String productId = (String) productEntry.getFields();
                                cachedHwProduct = (HWProduct) catalogArtifactCache.get(productId, HWProduct.class);

                                if (cachedHwProduct != null) {

                                    String manufacturer = null;
                                    if (cachedHwProduct.getManufacturer() != null) {
                                        manufacturer = APIUtils.checkAndHandleNA(cachedHwProduct.getManufacturer().getName());
                                    }
                                    String hwProductName = null;
                                    if (cachedHwProduct.getName() != null) {
                                        hwProductName = APIUtils.checkAndHandleNA(cachedHwProduct.getName());
                                    }

                                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                                    currGroupByEntryFields.put("hardware.category1", categoryLevel1);
                                    currGroupByEntryFields.put("hardware.category2", categoryLevel2);
                                    currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                                    currGroupByEntryFields.put("hardware.product", hwProductName);
                                    currGroupByEntryFields.put("hardware.category", category);
                                    long currGroupByEntryCount = productEntry.getCount();
                                    currRespEntry = new GenericGroupByIdResponseEntry();
                                    currRespEntry.setCount(currGroupByEntryCount);
                                    currRespEntry.setFields(currGroupByEntryFields);
                                    groupByIdResponseList.add(currRespEntry);
                                } else {
                                    // This hw product id is not in the cache. Log it as such.
                                    // Since we are doing bi-field group by, push category into the response, manufacturer as identified and the product as empty value
                                    // But this one has issue, because product happens to be null and not empty. So decided against doing it.
                                    log.info("groupByHwProductTwoLevel - HW Product Id: " + productId + " is not found in Cache.");
                                }
                            }
                        }
                    }
                } catch (ITAMCacheException e) {
                    log.error("Error while reading hardware product or taxonomy details from catalog cache.");
                    throw e;
                }finally {
                    long cacheProcessingTime = System.nanoTime();
                    monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(toString().valueOf(groupByList), esProcessingTime);
                }

            }
        }

        Instant finishTimeForCache = Instant.now();
        long timeElapsedForCache = Duration.between(startTimeForCache, finishTimeForCache).toMillis();
        log.info("Time taken to fetch asset data groupByHwProductTwoLevel from Cache for CustomerUUID : " + customerUUID + " is : " + timeElapsedForCache + "ms.");

        /*// TODO : Note that we are resetting the bucket count. This is because, while grouping over two attributes,
        // NOTE continued : the bucket count is total no of inner buckets.
        itamGrpByResponse.setBucketCount(groupByIdResponseList.size());*/
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);

        return itamGrpByResponse;
    }


    public ITAMGrpByResponse groupByHwModelTwoLevel(String customerUUID, String userUUID, String filterQuery, List<String> groupByList, Number limit, String sort, String startDate, String endDate, Long pageNumber, Long pageSize) throws ServiceException, ITAMCacheException, IOException, ValidationException {
        //for logging the time taken for count query
        Instant startTimeForES = Instant.now();
        long esProcessingStartTime = System.nanoTime();
        ElasticBiFieldGroupByResult elasticResult = itamAssetElasticSearchService.subGrpByForOSAndHW(customerUUID, userUUID, filterQuery, groupByList, startDate, endDate, false, GroupByType.COUNT.name(), GroupByType.COUNT.name(), limit, pageNumber, pageSize);
        long esProcessingTime = System.nanoTime() - esProcessingStartTime;
        monitoringConfig.getEsProcessingTagTimer().record(String.valueOf(groupByList), esProcessingTime);
        Instant finishTimeForES = Instant.now();
        long timeElapsedForES = Duration.between(startTimeForES, finishTimeForES).toMillis();
        log.info("Time taken to fetch asset data groupByHwModelTwoLevel from ES for CustomerUUID : " + customerUUID + " is : " + timeElapsedForES + "ms.");
        ITAMGrpByResponse itamGrpByResponse = new ITAMGrpByResponse();
        long totalCount = elasticResult.getTotalCount();
        itamGrpByResponse.setTotalCount(totalCount);

        long bucketCount = elasticResult.getBucketCount();
        itamGrpByResponse.setBucketCount(bucketCount);

        List<SubGroupByResponseEntry> subGroupByResponseEntries = elasticResult.getCount();
        /* Iterate through the ids in idFieldWithCountMap
        For each of those ids, look up the catalog artifact cache for the key as the id value
        The value for the key is a json object that needs to be de-serialized to that specific artifact DTO.
         */
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = new ArrayList<GenericGroupByIdResponseEntry>();
        //for logging the time taken for count query
        Instant startTimeForCache = Instant.now();
        long cacheProcessingStartTime = System.nanoTime();
        for (SubGroupByResponseEntry entry : subGroupByResponseEntries) {
            GenericGroupByIdResponseEntry currRespEntry = null;
            String id = (String) entry.getFields();
            if (Constants.UNKNOWN_ID.equals(id)) {
                currRespEntry = buildUnknownGroupByEntry(entry.getCount(), "hardware.category1",
                        "hardware.category2",
                        "hardware.manufacturer",
                        "hardware.product",
                        "hardware.model",
                        "hardware.category");
                groupByIdResponseList.add(currRespEntry);
            } else {
                HWModel cachedHwModel = null;
                Taxonomy cachedCategory = null;
                try {
                    cachedCategory = (Taxonomy) catalogArtifactCache.get(id, Taxonomy.class);
                    if (cachedCategory != null) {

                        String category = APIUtils.checkAndHandleNA(cachedCategory.getCategory());
                        String categoryLevel1 = APIUtils.checkAndHandleNA(cachedCategory.getLevel1());
                        String categoryLevel2 = APIUtils.checkAndHandleNA(cachedCategory.getLevel2());

                        List<SubGroupByResponseEntry> modelEntries = entry.getSubFields();

                        if (!CollectionUtils.isNullOrEmpty(modelEntries)) {
                            for (SubGroupByResponseEntry modelEntry : modelEntries) {
                                // TODO : Revisit
                                String modelId = (String) modelEntry.getFields();
                                cachedHwModel = (HWModel) catalogArtifactCache.get(modelId, HWModel.class);

                                if (cachedHwModel != null) {

                                    String manufacturer = null;
                                    if (cachedHwModel.getManufacturer() != null) {
                                        manufacturer = APIUtils.checkAndHandleNA(cachedHwModel.getManufacturer().getName());
                                    }
                                    String hwModel = null;
                                    if (cachedHwModel.getName() != null) {
                                        hwModel = APIUtils.checkAndHandleNA(cachedHwModel.getName());
                                    }
                                    String hwProductName = null;
                                    if (cachedHwModel.getName() != null) {
                                        hwProductName = APIUtils.checkAndHandleNA(cachedHwModel.getHwproduct().getName());
                                    }

                                    LinkedHashMap<String, String> currGroupByEntryFields = new LinkedHashMap<>();
                                    currGroupByEntryFields.put("hardware.category1", categoryLevel1);
                                    currGroupByEntryFields.put("hardware.category2", categoryLevel2);
                                    currGroupByEntryFields.put("hardware.manufacturer", manufacturer);
                                    currGroupByEntryFields.put("hardware.product", hwProductName);
                                    currGroupByEntryFields.put("hardware.model", hwModel);
                                    currGroupByEntryFields.put("hardware.category", category);
                                    long currGroupByEntryCount = modelEntry.getCount();
                                    currRespEntry = new GenericGroupByIdResponseEntry();
                                    currRespEntry.setCount(currGroupByEntryCount);
                                    currRespEntry.setFields(currGroupByEntryFields);
                                    groupByIdResponseList.add(currRespEntry);
                                } else {
                                    // This hw model id is not in the cache. Log it as such.
                                    // Since we are doing bi-field group by, push category into the response, manufacturer as identified and the product and model as empty values.
                                    // But this one has issue, because product and model happens to be null and not empty. So decided against doing it.
                                    log.info("groupByHwModelTwoLevel - HW Model Id: " + modelId + " is not found in Cache.");

                                }
                            }
                        }
                    }
                } catch (ITAMCacheException e) {
                    log.error("Error while reading hardware model or taxonomy details from catalog cache.");
                    throw e;
                }finally {
                    long cacheProcessingTime = System.nanoTime() - cacheProcessingStartTime;
                    monitoringConfig.getGroupByAssetInfoTagCacheTimer().record(String.valueOf(groupByList), cacheProcessingTime);
                }

            }
        }
        Instant finishTimeForCache = Instant.now();
        long timeElapsedForCache = Duration.between(startTimeForCache, finishTimeForCache).toMillis();
        log.info("Time taken to fetch asset data groupByHwModelTwoLevel from Cache for CustomerUUID : " + customerUUID + " is : " + timeElapsedForCache + "ms.");

        /*// TODO : Note that we are resetting the bucket count. This is because, while grouping over two attributes,
        // NOTE continued : the bucket count is total no of inner buckets.
        itamGrpByResponse.setBucketCount(groupByIdResponseList.size());*/
        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);

        return itamGrpByResponse;
    }

    private ITAMGrpByResponse sortAndPaginationForGrpByOpenPorts(String sort, ITAMGrpByResponse itamGrpByResponse, Long pageSize, Long pageNumber) {
        List<GenericGroupByIdResponseEntry> groupByIdResponseList = itamGrpByResponse.getGenericGroupByIdResponseEntries();
        if (sort != null && !sort.isEmpty()) {
            LinkedHashMap<String, String> sortParamMap = elasticSearchUtil.convertMultiJsonToMap(sort);
            log.debug("sort parameter map : {}", sortParamMap);
            if (sortParamMap.containsKey("openPort.protocol")) {
                Collections.sort(groupByIdResponseList, new Comparator<GenericGroupByIdResponseEntry>() {
                    @Override
                    public int compare(GenericGroupByIdResponseEntry o1, GenericGroupByIdResponseEntry o2) {
                        if (Constants.ASC.equalsIgnoreCase(sortParamMap.get("openPort.protocol"))) {
                            return ((LinkedHashMap<String, String>) (o1.getFields())).get("openPort.protocol").compareToIgnoreCase(((LinkedHashMap<String, String>) (o2.getFields())).get("openPort.protocol"));
                        } else {
                            return ((LinkedHashMap<String, String>) (o2.getFields())).get("openPort.protocol").compareToIgnoreCase(((LinkedHashMap<String, String>) (o1.getFields())).get("openPort.protocol"));
                        }
                    }
                });
            }
        }

        itamGrpByResponse.setGenericGroupByIdResponseEntries(groupByIdResponseList);

        if (pageSize > 0 && pageSize.longValue() < itamGrpByResponse.getBucketCount()) {
            itamGrpByResponse = getPaginatedResultForOpenPorts(pageNumber, pageSize, itamGrpByResponse);
        }

        return itamGrpByResponse;
    }


    public AssetDetailsForTrafficSummaryResponse getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) {

        AssetDetailsForTrafficSummaryResponse assetDetailsForTrafficSummaryResponse = new AssetDetailsForTrafficSummaryResponse();

        try {
            long cassProcessingStartTime = System.nanoTime();
            AssetDetails assetDetails = itamPSAssetCassandraService.getAssetDetailsForTrafficSummary(customerUUID, assetUUID);
            long cassProcessingTime = System.nanoTime() - cassProcessingStartTime;
            monitoringConfig.getAssetDetailsApiCassTimer().record(cassProcessingTime, TimeUnit.NANOSECONDS);
            assetDetailsForTrafficSummaryResponse.setAssetFoundFlag(true);
            if (assetDetails == null) {

                long esProcessingStartTime = System.nanoTime();
                ElasticResult elasticResult = itamAssetElasticSearchService.getAssetDetailsForTrafficSummary(customerUUID, assetUUID);
                LinkedList<Map<String, Object>> elasticResultMap = elasticResult.getData();

                if (elasticResultMap.isEmpty() || elasticResultMap == null) {
                    assetDetailsForTrafficSummaryResponse.setAssetFoundFlag(false);
                } else {

                    for (Map<String, Object> esResultEntry : elasticResultMap) {
                        if (esResultEntry.containsKey("asset")) {
                            Map<String, Object> assetMap = (Map<String, Object>) esResultEntry.get("asset");
                            if (assetMap.containsKey("name")) {
                                assetDetailsForTrafficSummaryResponse.setAssetName((String) assetMap.get("name"));
                            }
                            if (assetMap.containsKey("address")) {
                                assetDetailsForTrafficSummaryResponse.setIpAddress((String) assetMap.get("address"));
                            }
                            if (assetMap.containsKey("macAddress")) {
                                assetDetailsForTrafficSummaryResponse.setMacAddress((String) assetMap.get("macAddress"));
                            }
                            if (assetMap.containsKey("lastLoggedOnUser")) {
                                assetDetailsForTrafficSummaryResponse.setLastLoggedOnUser((String) assetMap.get("lastLoggedOnUser"));
                            }
                        }

                        if (esResultEntry.containsKey("lastSeen")) {
                            assetDetailsForTrafficSummaryResponse.setLastSeen((Long) esResultEntry.get("lastSeen"));
                        }

                        if (esResultEntry.containsKey("hardware")) {
                            Map<String, Object> hardwareMap = (Map<String, Object>) esResultEntry.get("hardware");
                            if (hardwareMap.containsKey("category")) {
                                assetDetailsForTrafficSummaryResponse.setHwCategory((String) hardwareMap.get("category"));
                            }
                            if (hardwareMap.containsKey("model")) {
                                assetDetailsForTrafficSummaryResponse.setHwModel((String) hardwareMap.get("model"));
                            }

                        }

                        if (esResultEntry.containsKey("operatingSystem")) {
                            Map<String, Object> OsMap = (Map<String, Object>) esResultEntry.get("operatingSystem");
                            if (OsMap.containsKey("fullName")) {
                                assetDetailsForTrafficSummaryResponse.setOsFullName((String) OsMap.get("fullName"));
                            }
                        }

                        if (esResultEntry.containsKey("tagIds")) {
                            List<Integer> tagIds = (List<Integer>) esResultEntry.get("tagIds");
                            Set<Integer> tagIdsSet = new HashSet<>();

                            for (Integer tagId : tagIds) {
                                tagIdsSet.add(tagId);
                            }
                            if (tagIdsSet != null || !(tagIdsSet.isEmpty())) {
                                List<TagInfo> tagInfoList = apiUtils.getTagDetailsForTagIds(tagIdsSet);
                                assetDetailsForTrafficSummaryResponse.setTagDetails(tagInfoList);
                            }
                        }
                    }
                }
            } else {
                PSAsset asset = assetDetails.getAsset();
                if (asset != null) {
                    assetDetailsForTrafficSummaryResponse.setAssetName(asset.getName());
                    assetDetailsForTrafficSummaryResponse.setMacAddress(asset.getMacAddress());
                    assetDetailsForTrafficSummaryResponse.setIpAddress(asset.getAddress());
                    assetDetailsForTrafficSummaryResponse.setLastLoggedOnUser(asset.getLastLoggedOnUser());
                }

                PSHardware hardware = assetDetails.getHardware();
                if (hardware != null) {
                    assetDetailsForTrafficSummaryResponse.setHwCategory(hardware.getCategory());
                    assetDetailsForTrafficSummaryResponse.setHwModel(hardware.getModel());
                }

                PSOperatingSystem operatingSystem = assetDetails.getOperatingSystem();
                if (operatingSystem != null) {
                    assetDetailsForTrafficSummaryResponse.setOsFullName(operatingSystem.getFullName());
                }


                if (assetDetails.getTagIds() != null) {
                    List<Long> tagIds = (List<Long>) assetDetails.getTagIds();
                    Set<Integer> tagIdsSet = new HashSet<>();

                    for (Long tagId : tagIds) {
                        tagIdsSet.add(tagId.intValue());
                    }
                    List<TagInfo> tagInfoList = apiUtils.getTagDetailsForTagIds(tagIdsSet);
                    assetDetailsForTrafficSummaryResponse.setTagDetails(tagInfoList);
                }


            }
        } catch (Exception e) {
            log.error(" Exception occurred while building the response for assetDetails of traffic summary for customer[{}] and asset [{}]", customerUUID, assetUUID, e);

        }

        return assetDetailsForTrafficSummaryResponse;
    }


    public String fetchMigrationStatusFromCache(String customerUUID){
        String status = "";
        try {
            //customerMigrationStatusCache.put(customerUUID+"test", MigrationStatusEnum.COMPLETED.toString(),28460);
           status = customerMigrationStatusCache.get(customerUUID);
        }catch (Exception e){
            log.error("Error occurred while fetching status for customer [{}]", customerUUID);
            throw e;
        }

       return status;
    }

    public String updateMigrationStatus(String customerUUID, String status){
        String result = "";
        try {
            if(status.equalsIgnoreCase(FAILED.name())) {
                customerMigrationStatusCache.put(customerUUID, FAILED.name(), esConfig.getCustomerMigrationStatusTtl());
            }else if (status.equalsIgnoreCase(NOT_STARTED.name())){
                customerMigrationStatusCache.put(customerUUID, NOT_STARTED.toString(), esConfig.getCustomerMigrationStatusTtl());
            }else if(status.equalsIgnoreCase(IN_PROGRESS.name())){
                customerMigrationStatusCache.put(customerUUID, IN_PROGRESS.name(), esConfig.getCustomerMigrationStatusTtl());
            }else if(status.equalsIgnoreCase(COMPLETED.name())){
                customerMigrationStatusCache.put(customerUUID, COMPLETED.name(), esConfig.getCustomerMigrationStatusTtl());
            }
            result = "Successfully updated";
        }catch (Exception e){
            result = "Failed";
            log.error("Error occurred while fetching status for customer [{}]", customerUUID);
            throw e;
        }

        return result;
    }

}
