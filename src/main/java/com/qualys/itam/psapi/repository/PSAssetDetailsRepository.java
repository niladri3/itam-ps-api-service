package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.CassandraID;

import java.util.List;

//import com.qualys.itam.schema.dto.psa.PSTraffic;


public interface PSAssetDetailsRepository extends CRUDRepository<PSAssetDetails, CassandraID, ResultSet, ResultSetFuture> {

    AssetDetails getByCustUUIDAndAssetUUID(String customerUUID, String assetUUID) throws ITAMCassandraException;

    List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerUUID, List<String> assetUUIDs, int batchSize) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetails(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;


    PSAssetDetails getPSAssetDetailsOpenPorts(String customerUUID, String assetUUID) throws ITAMDatabaseException;
    PSAssetDetails getPSAssetMergeHistory(String customerUUID, String assetUUID) throws ITAMCassandraException;

    AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;

    /*
    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;
    */

}