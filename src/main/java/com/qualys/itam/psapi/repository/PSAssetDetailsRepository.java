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


    List<PSAssetDetails> getByCustLeIdAndLeAssetIds(String customerId, List<String> leAssetIds) throws ITAMDatabaseException;

    List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerId, List<String> leAssetIds, int batchSize) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetails(String customerId, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsAssetSummary(String customerId, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsSystemInformation(String customerId, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsNetworkInformation(String customerId, String leAssetId) throws ITAMDatabaseException;


    PSAssetDetails getPSAssetDetailsOpenPorts(String customerId, String leAssetId) throws ITAMDatabaseException;
    PSAssetDetails getPSAssetMergeHistory(String customerId, String leAssetId) throws ITAMCassandraException;

    /*
    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;
    */

}