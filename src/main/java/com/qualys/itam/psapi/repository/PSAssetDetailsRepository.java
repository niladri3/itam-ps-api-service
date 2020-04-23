package com.qualys.itam.psapi.repository;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;




public interface PSAssetDetailsRepository  {

    AssetDetails getByCustUUIDAndAssetUUID(String customerUUID, String assetUUID) throws ITAMCassandraException;


    AssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetMergeHistory(String customerUUID, String assetUUID) throws ITAMCassandraException;

    AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;

    /*
    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;
    */

    AssetDetails getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) throws ITAMCassandraException;

}