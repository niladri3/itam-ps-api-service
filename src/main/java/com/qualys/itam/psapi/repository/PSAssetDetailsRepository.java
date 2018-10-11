package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.CassandraID;

import java.util.List;

//import com.qualys.itam.schema.dto.psa.PSTraffic;


public interface PSAssetDetailsRepository extends CRUDRepository<PSAssetDetails, CassandraID, ResultSet, ResultSetFuture> {


    List<PSAssetDetails> getByCustLeIdAndLeAssetIds(String customerUUID, List<String> leAssetIds) throws ITAMDatabaseException;

    PSAssetDetails getByCustUUIDAndLeAssetId(String customerUUID, String leAssetId) throws ITAMCassandraException;

    List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerUUID, List<String> leAssetIds, int batchSize) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetails(String customerUUID, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String leAssetId) throws ITAMDatabaseException;


    PSAssetDetails getPSAssetDetailsOpenPorts(String customerUUID, String leAssetId) throws ITAMDatabaseException;
    PSAssetDetails getPSAssetMergeHistory(String customerUUID, String leAssetId) throws ITAMCassandraException;

    PSAssetDetails getAssetScannerDetails(String customerUUID, String leAssetId) throws ITAMCassandraException;

    /*
    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;
    */

}