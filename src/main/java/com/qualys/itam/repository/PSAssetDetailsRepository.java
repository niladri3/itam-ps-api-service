package com.qualys.itam.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
import com.qualys.itam.schema.dto.CassandraID;

import java.util.List;

public interface PSAssetDetailsRepository extends CRUDRepository<PSAssetDetails, CassandraID, ResultSet, ResultSetFuture> {

    /**
     * Fetches asset details for customer's assets.
     *
     * @param customerId
     * @param leId
     * @param leAssetIds
     * @return
     */
    List<PSAssetDetails> getByleAssetIds(long customerId, String leId, List<String> leAssetIds) throws ITAMDatabaseException;

    PSAssetDetails getByleAssetId(long customerId, String leId, String leAssetId) throws ITAMDatabaseException;
}