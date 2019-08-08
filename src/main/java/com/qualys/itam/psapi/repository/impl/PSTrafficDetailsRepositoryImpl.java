package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.ps.common.schema.datastax.tables.TrafficDetails;
import com.qualys.itam.ps.datastore.accessors.TrafficDetailsAccessor;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSTrafficDetailsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Created by shinge on 6/19/2018.
 */
@Repository
public class PSTrafficDetailsRepositoryImpl  implements PSTrafficDetailsRepository {

    @Autowired
    private TrafficDetailsAccessor trafficDetailsAccessor;

    @Override
    public List<TrafficDetails> readByAppAsServerAndServiceFamilyForTSRange(String customerUUID, String assetUUID, String application, String serviceFamily, String detectedService, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        List<TrafficDetails> psTrafficList = null;
        try {
                  return  trafficDetailsAccessor.readByAppAsServerAndServiceFamilyForTSRange(customerUUID, assetUUID, application, serviceFamily, detectedService, trafficAs, startTs,endTs).all();
        } catch (Exception e) {
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
       // return psTrafficList;
    }


}
