package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.ps.common.schema.datastax.tables.TrafficDetails;
import com.qualys.itam.ps.common.schema.dto.PSTraffic;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.model.elasticsearch.TrafficVolume;
import com.qualys.itam.schema.dto.CassandraID;

import java.util.List;

/**
 * Created by shinge on 6/19/2018.
 */
public interface PSTrafficDetailsRepository extends CRUDRepository<PSTraffic, CassandraID, ResultSet, ResultSetFuture> {

    List<TrafficDetails> readByAppAsServerAndServiceFamilyForTSRange(String customerUUID, String assetUUID,
                                                                     String application, String serviceFamily, String detectedService, String TrafficAs, Long startTs, Long endTs) throws ITAMCassandraException;

}
