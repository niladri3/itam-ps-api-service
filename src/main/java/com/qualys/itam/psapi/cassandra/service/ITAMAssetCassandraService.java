package com.qualys.itam.psapi.cassandra.service;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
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


    public AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetScannerDetails(customerUUID, assetUUID);
    }

    public AssetDetails getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException {
        return ApplicationContextProvider.getApplicationContext().getBean(PSAssetDetailsRepository.class)
                .getAssetDetailsForTrafficSummary(customerUUID, assetUUID);
    }
}
