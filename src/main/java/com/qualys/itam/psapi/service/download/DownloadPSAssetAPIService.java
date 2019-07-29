package com.qualys.itam.psapi.service.download;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.udts.PSInventory;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.ps.common.schema.dto.udt.*;
import com.qualys.itam.psapi.cassandra.service.ITAMAssetCassandraService;
import com.qualys.itam.psapi.elasticsearch.response.ESAssetIdsSearchResult;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.exception.ValidationException;
import com.qualys.itam.psapi.model.download.*;
import com.qualys.itam.psapi.model.elasticsearch.*;
import com.qualys.itam.psapi.response.GenericGroupByIdResponseEntry;
import com.qualys.itam.psapi.response.download.ITAMPSAssetDownloadResponse;
import com.qualys.itam.psapi.service.Constants;
import com.qualys.itam.psapi.service.ITAMAssetElasticSearchService;
import com.qualys.itam.psapi.util.APIUtils;
import com.qualys.itam.psapi.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

@Service
@Slf4j
public class DownloadPSAssetAPIService {

    @Autowired
    private ITAMAssetElasticSearchService itamAssetElasticSearchService;

    @Autowired
    private ITAMAssetCassandraService itamAssetCassandraService;


    // Get list of aset ids and total count from elastic search
    // Retrieve asset details and other details from cassandra
    // Build a result from the total count and read details.
    public ITAMPSAssetDownloadResponse paginationSearch(String customerUUID, String filterQuery, int pageNumber, int pageSize, String sort, String startDate, String endDate) throws ValidationException, ITAMDatabaseException {
        ESAssetIdsSearchResult elasticResult = itamAssetElasticSearchService.paginationSearchForAssetIds(customerUUID, filterQuery, pageNumber, pageSize, sort, startDate, endDate);

        ITAMPSAssetDownloadResponse itamAssetSearchResponse = new ITAMPSAssetDownloadResponse();
        itamAssetSearchResponse.setTotalCount(elasticResult.getTotalCount());
        log.info("Total no. of matching assets found in ES : {}", elasticResult.getTotalCount());
        if (elasticResult.getTotalCount() == 0 || CollectionUtils.isNullOrEmpty(elasticResult.getIds())) {
            log.info("No matching assets found in ES. Returning.");
            itamAssetSearchResponse.setItamAssetDownloadResponse(new ArrayList<>());
            return itamAssetSearchResponse;
        }

        int numberOfAssetsMissingInCassandra = 0;
        log.info("Fetching asset details for download from Cassandra.");
        Instant outerStartCassTime = Instant.now();
        List<AssetDetails> assetDetailsDTOs = new ArrayList<>();
        for (String assetUUID : elasticResult.getIds()) {
            AssetDetails assetDetailsDTO = itamAssetCassandraService.getByCustUUIDAndAssetUUID(customerUUID, assetUUID);
            if (assetDetailsDTO != null) {
                assetDetailsDTOs.add(assetDetailsDTO);
            } else {
                numberOfAssetsMissingInCassandra += 1;
                log.info("Asset with Id [{}] for customer Id [{}] was not found in cassandra.", assetUUID, elasticResult.getCustomerId());
            }
        }
        Instant outerFinishCassTime = Instant.now();
        long totalCassTimeElapsed = Duration.between(outerStartCassTime, outerFinishCassTime).toMillis();
        log.info("Total time taken to fetch assets for download from Cassandra took " + totalCassTimeElapsed + " ms.");
        log.info("Total no. of matching assets found in Cassandra : {}" + assetDetailsDTOs.size());

        if (numberOfAssetsMissingInCassandra > 0 ) {
            long totalCount = elasticResult.getTotalCount() - numberOfAssetsMissingInCassandra;
            log.info("[{}] out of [{}] assets were not found in cassandra. Updating total count to [{}]", numberOfAssetsMissingInCassandra, elasticResult.getIds().size(), totalCount);
            // Note that numberOfAssetsMissingInCassandra indicates only the assets missing from cassandra the current pagination request. There could be even more such assets
            // note continued : in the next pages.
            itamAssetSearchResponse.setTotalCount(totalCount);
        }
        List<DownloadAssetResponse> allAssetInfoList = null;
        if (!CollectionUtils.isNullOrEmpty(assetDetailsDTOs)) {
            allAssetInfoList = new ArrayList<>();
            for (AssetDetails assetDetailsAllDTO : assetDetailsDTOs) {
                allAssetInfoList.add(buildAssetDownloadSearchResult(assetDetailsAllDTO));
            }
            itamAssetSearchResponse.setAllAssetInfoList(allAssetInfoList);
        } else {
            log.info("No matching assets found in cassandra.");
            itamAssetSearchResponse.setAllAssetInfoList(new ArrayList<>());
        }

        return itamAssetSearchResponse;
    }


    private DownloadAssetResponse buildAssetDownloadSearchResult(AssetDetails assetDetailsDTO) {
        log.debug("Reconciled asset details read from cassandra : [{}]", assetDetailsDTO);
        DownloadAssetResponse downloadAssetResponse = null;
        if (assetDetailsDTO == null) {
            log.debug("Asset details after parsing cassandra result : [{}]", downloadAssetResponse);
            return null;
        }

        downloadAssetResponse = new DownloadAssetResponse();
        DownloadAssetInfo assetInfo = new DownloadAssetInfo();
        // set asset UUID
        assetInfo.setUuid(assetDetailsDTO.getAssetUUID());

        com.qualys.itam.ps.common.schema.datastax.udts.PSAsset asset = assetDetailsDTO.getAsset();
        // read details from asset
        if (asset != null) {
            assetInfo.setId(asset.getAssetUUID());
            assetInfo.setName(asset.getName());
            assetInfo.setNetbiosName(asset.getNetbiosName());
            assetInfo.setIpInterfaces(buildIpInterfaces(assetDetailsDTO));

            downloadAssetResponse.setAsset(assetInfo);
            //downloadAssetResponse.setTag(buildTagInfo(asset));
            downloadAssetResponse.setLastLoggedOnUser(asset.getLastLoggedOnUser());
        }

        // set OS info
        downloadAssetResponse.setOperatingSystem(buildOSInfo(assetDetailsDTO));

        // set hardware info
        downloadAssetResponse.setHardware(buildHardwareInfo(assetDetailsDTO));

        // set inventory info.
        downloadAssetResponse.setInventory(buildInventoryInfo(assetDetailsDTO));

        // set Scanner Appliance Id (leid)
        downloadAssetResponse.setLeid(assetDetailsDTO.getLeId());

        log.debug("Asset details after parsing cassandra result : [{}]", downloadAssetResponse);

        return downloadAssetResponse;
    }



    private InventoryInfo buildInventoryInfo(AssetDetails assetDetailsAllDTO) {
        InventoryInfo inventoryInfo = null;
        PSInventory inventory = assetDetailsAllDTO.getInventory();
        if (inventory != null) {
            inventoryInfo = new InventoryInfo();
            inventoryInfo.setLastUpdated(APIUtils.getDate(inventory.getLastUpdated()));
            inventoryInfo.setCreated(APIUtils.getDate(inventory.getCreated()));
            inventoryInfo.setSource(inventory.getSource());
            inventoryInfo.setScannerLastLocation(inventory.getLastLocation());
        }
        return inventoryInfo;
    }


    private HardwareInfo buildHardwareInfo(AssetDetails assetDetailsDTO) {
        com.qualys.itam.ps.common.schema.datastax.udts.PSHardware hardware = assetDetailsDTO.getHardware();
        DownloadHardwareInfo hardwareInfo = null;
        if (hardware != null) {
            hardwareInfo = new DownloadHardwareInfo();
            // set taxonomy details.
            TaxonomyInfo taxonomy = new TaxonomyInfo();
            taxonomy.setCategory(hardware.getCategory());
            taxonomy.setLevel1(APIUtils.checkAndHandleNA(hardware.getCategory1()));
            taxonomy.setLevel2(APIUtils.checkAndHandleNA(hardware.getCategory2()));
            hardwareInfo.setTaxonomy(taxonomy);

            hardwareInfo.setFullName(hardware.getFullName());
            hardwareInfo.setHwProductName(APIUtils.checkAndHandleNA(hardware.getProduct()));
            hardwareInfo.setHwProductModel(APIUtils.checkAndHandleNA(hardware.getModel()));
            hardwareInfo.setManufacturer(APIUtils.checkAndHandleNA(hardware.getManufacturer()));
            hardwareInfo.setToken1(hardware.getToken1());
            hardwareInfo.setToken2(hardware.getToken2());
            hardwareInfo.setToken3(hardware.getToken3());
            if (hardware.getConfidence() != null )
            {
                hardwareInfo.setHwConfidenceLevel(hardware.getConfidence().getLevel() == null ? "" : hardware.getConfidence().getLevel().toString());
                hardwareInfo.setHwConfidencePercentage(hardware.getConfidence().getPercentage() == null ? 0L : hardware.getConfidence().getPercentage());
            }

            if (hardware.getLifecycle() != null) {
                DownloadHardwareInfo.LifeCycle lifeCycle = new DownloadHardwareInfo.LifeCycle();
                lifeCycle.setStage(hardware.getLifecycle().getStage());
                lifeCycle.setGaDate(APIUtils.getDate(hardware.getLifecycle().getGa()));
                hardwareInfo.setLifeCycle(lifeCycle);
            }

            hardwareInfo.setProductFamily(hardware.getProductFamily());
        }
        return hardwareInfo;
    }


    private OSInfo buildOSInfo(AssetDetails assetDetailsDTO) {
        com.qualys.itam.ps.common.schema.datastax.udts.PSOperatingSystem os = assetDetailsDTO.getOperatingSystem();
        DownloadOSInfo osInfo = null;
        if (os != null) {
            osInfo = new DownloadOSInfo();
            osInfo.setFullName(os.getFullName());

            // set taxonomy details.
            TaxonomyInfo taxonomy = new TaxonomyInfo();
            taxonomy.setCategory(os.getCategory());
            taxonomy.setLevel1(APIUtils.checkAndHandleNA(os.getCategory1()));
            taxonomy.setLevel2(APIUtils.checkAndHandleNA(os.getCategory2()));
            osInfo.setTaxonomy(taxonomy);

            osInfo.setOsProductName(APIUtils.checkAndHandleNA(os.getProduct()));
            osInfo.setOsEdition(APIUtils.checkAndHandleNA(os.getEdition()));
            osInfo.setOsMarketVersion(APIUtils.checkAndHandleNA(os.getMarketVersion()));
            osInfo.setOsUpdate(APIUtils.checkAndHandleNA(os.getUpdate()));
            osInfo.setOsVersion(APIUtils.checkAndHandleNA(os.getVersion()));
            // NOTE : Required when os is unknown.
            osInfo.setToken1(os.getToken1());
            osInfo.setToken2(os.getToken2());
            osInfo.setToken3(os.getToken3());

            if (os.getConfidence() != null ) {
                if (os.getConfidence().getLevel() != null) {
                    osInfo.setOsConfidenceLevel(APIUtils.checkAndHandleNA(os.getConfidence().getLevel().toString()));
                    osInfo.setOsConfidencePercentage(os.getConfidence().getPercentage() == null ? 0L : os.getConfidence().getPercentage());
                }
            }
            osInfo.setProductFamily(os.getProductFamily());
        }
        return osInfo;
    }


    private List<IPInterface> buildIpInterfaces(AssetDetails assetDetailsDTO) {
        List<IPInterface> ipInterfaces = null;
        if (assetDetailsDTO.getInterfaces() != null) {
            ipInterfaces = new ArrayList<>();
            for (com.qualys.itam.ps.common.schema.datastax.udts.PSInterface i : assetDetailsDTO.getInterfaces()) {
                DownloadIPInterface ipInterface = new DownloadIPInterface();
                ipInterface.setHostname(i.getHostname());
                ipInterface.setMacAddress(i.getMacAddress());
                ipInterface.setIpAddresses(i.getAddress());
                if(i.getIsActive() != null) {
                    ipInterface.setActive(i.getIsActive());
                }else{
                    ipInterface.setActive(true);
                }
                if( i.getInactiveTimestamp() != null ){
                    ipInterface.setInactiveTimestamp(i.getInactiveTimestamp());
                }
                if(i.getReleasedAddress() != null){
                    ipInterface.setReleasedIpAddresses(i.getReleasedAddress());
                }
                ipInterfaces.add(ipInterface);
            }
        }
        return ipInterfaces;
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




}
