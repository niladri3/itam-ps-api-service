package com.qualys.itam.psapi.service;

import com.qualys.itam.ps.common.cache.config.ApplicationContextProvider;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.exception.ITAMDatabaseException;
import com.qualys.itam.psapi.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import org.springframework.stereotype.Service;


@Service
public class ITAMAssetCassandraService {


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


    public AssetDetails getAssetAttributes(String customerUUID, String assetUUID) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetAttributes(customerUUID, assetUUID);
    }


    public AssetDetails getAssetDetailsForCAPS(String customerUuid, String assetUuid) throws ITAMCassandraException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetDetails(customerUuid, assetUuid);
    }

    public AssetDetails getActiveAsset(String customerUUID, String assetUUID) throws Exception {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getActiveAsset(customerUUID, assetUUID);
    }
}
