package com.qualys.itam.psapi.repository;

import com.qualys.itam.ps.common.schema.datastax.tables.TrafficDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;


import java.util.List;

/**
 * Created by shinge on 6/19/2018.
 */
public interface PSTrafficDetailsRepository  {

    List<TrafficDetails> readByAppAsServerAndServiceFamilyForTSRange(String customerUUID, String assetUUID,
                                                                     String application, String serviceFamily, String detectedService, String TrafficAs, Long startTs, Long endTs) throws ITAMCassandraException;

}
