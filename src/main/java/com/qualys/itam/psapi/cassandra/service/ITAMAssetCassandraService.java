package com.qualys.itam.psapi.cassandra.service;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.datastax.tables.TrafficDetails;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.ps.common.schema.dto.PSTraffic;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.repository.PSTrafficDetailsRepository;
import com.qualys.itam.service.config.ApplicationContextProvider;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class ITAMAssetCassandraService {

    public AssetDetails getByCustUUIDAndAssetUUID(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByCustUUIDAndAssetUUID(customerId, assetUUID);
    }

    public List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerId, List<String> assetUUIDs, int batchSize) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByLeAssetIdsWithBatch(customerId, assetUUIDs, batchSize);
    }

    public PSAssetDetails getPSAssetDetails(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetails(customerId, assetUUID);
    }

    public AssetDetails getPSAssetDetailsAssetSummary(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsAssetSummary(customerId, assetUUID);
    }

    public AssetDetails getPSAssetDetailsSystemInformation(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsSystemInformation(customerId, assetUUID);
    }

    public AssetDetails getPSAssetDetailsNetworkInformation(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsNetworkInformation(customerId, assetUUID);
    }

    public PSAssetDetails getPSAssetMergeHistory(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetMergeHistory(customerId, assetUUID);
    }


    public PSAssetDetails getPSAssetDetailsOpenPorts(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsOpenPorts(customerId, assetUUID);
    }


    /*
    public List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsTraffic(customerId, leId, leAssetId);
    }
    */

    /*
    public PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leId, String leAssetId) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficLatest(customerId, leId, leAssetId);
    }
    */

    /*
    public PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leId, String leAssetId, Long timestamp) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetDetailsDestPortServicesTrafficForTimeStamp(customerId, leId, leAssetId, timestamp);
    }
    */

    public List<TrafficDetails> getTrafficDetailsByAppTrafficAsAndServiceFamilyForTSRange(String customerId, String assetUUID, String application, String serviceFamily, String detectedService, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSTrafficDetailsRepository.class)
                .readByAppAsServerAndServiceFamilyForTSRange(customerId, assetUUID, application, serviceFamily, detectedService, trafficAs, startTs, endTs);
    }

    public AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetScannerDetails(customerUUID, assetUUID);
    }
}
