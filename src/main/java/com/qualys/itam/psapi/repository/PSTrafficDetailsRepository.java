package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.ps.common.schema.dto.PSTraffic;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.schema.dto.CassandraID;

import java.util.List;

/**
 * Created by shinge on 6/19/2018.
 */
public interface PSTrafficDetailsRepository extends CRUDRepository<PSTraffic, CassandraID, ResultSet, ResultSetFuture> {

    List<PSTraffic> readByAppAsServerAndServiceFamilyForTSRange(String customerUUID, List<String> leAssetIds,
                                                                String application, String serviceFamily, String detectedService, String TrafficAs, Long startTs, Long endTs) throws ITAMCassandraException;

    /*List<PSTraffic> readByAppAsClientAndServiceFamilyForTSRange(String customerId, String leAssetIdFrom, String application, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException;*/
}
