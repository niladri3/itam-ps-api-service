package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.ps.common.schema.dto.PSTraffic;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSTrafficDetailsRepository;
import info.archinnov.achilles.generated.manager.PSTraffic_Manager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Created by shinge on 6/19/2018.
 */
@Repository
public class PSTrafficDetailsRepositoryImpl extends CassandraCRUDRepositoryImpl<PSTraffic> implements PSTrafficDetailsRepository {

    @Autowired
    private PSTraffic_Manager psTrafficManager;

    @Override
    public List<PSTraffic> readByAppAsServerAndServiceFamilyForTSRange(String customerUUID, String assetUUID, String application, String serviceFamily, String detectedService, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        List<PSTraffic> psTrafficList = null;
        try {
            psTrafficList = psTrafficManager.dsl().select()
                    .ipAddressFrom()
                    .ipAddressTo()
                    .serverPort()
                    .protocol()
                    .timestamp()
                    .txBytes()
                    .rxBytes()
                    .fromBaseTable().where().customerUUID().Eq(customerUUID).assetUUIDFrom().Eq(assetUUID)
                    .serverApplication().Eq(application)
                    .serviceFamily().Eq(serviceFamily)
                    .detectedService().Eq(detectedService)
                    .trafficAs().Eq(trafficAs)
                    .timestamp().Gte_And_Lte(startTs, endTs)
                    .getList();
        } catch (Exception e) {
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return psTrafficList;
    }


}
