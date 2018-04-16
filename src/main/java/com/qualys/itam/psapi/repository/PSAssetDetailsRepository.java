package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.CassandraID;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
import com.qualys.itam.schema.dto.psa.PSTraffic;

import java.util.List;
import java.util.Map;


public interface PSAssetDetailsRepository extends CRUDRepository<PSAssetDetails, CassandraID, ResultSet, ResultSetFuture> {


    //List<PSAssetDetails> getByCustLeIdAndLeAssetIds(long customerId, Map<String, String> LeIdLeAssetIdsMap) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetails(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsAssetSummary(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsSystemInformation(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsNetworkInformation(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsOpenPorts(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;


}