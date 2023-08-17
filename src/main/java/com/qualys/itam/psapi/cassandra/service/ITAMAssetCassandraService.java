package com.qualys.itam.psapi.cassandra.service;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.service.config.ApplicationContextProvider;
import org.springframework.stereotype.Service;


@Service
public class ITAMAssetCassandraService {

    public AssetDetails getByCustUUIDAndAssetUUID(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getByCustUUIDAndAssetUUID(customerId, assetUUID);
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

    public AssetDetails getPSAssetMergeHistory(String customerId, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getPSAssetMergeHistory(customerId, assetUUID);
    }


    public AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetScannerDetails(customerUUID, assetUUID);
    }

    public AssetDetails getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetDetailsForTrafficSummary(customerUUID, assetUUID);
    }

    public AssetDetails getAssetAttributes(String customerUUID, String assetUUID) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetAttributes(customerUUID,assetUUID);
    }

    public AssetDetails getAssetDetailsForMigration(String customerUUID, String assetUUID) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetAttributes(customerUUID,assetUUID);
    }

    public AssetDetails getAssetDetailsForCAPS(String customerUuid, String assetUuid) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetDetails(customerUuid,assetUuid);
    }
}
