package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSTrafficDetailsRepository;
import com.qualys.itam.schema.dto.psa.PSTraffic;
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
    public List<PSTraffic> readByAppAsServerAndServiceFamilyForTSRange(String customerId, String leAssetId, String application, String detectedService, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        List<PSTraffic> psTrafficList = null;
        try {
            psTrafficList = psTrafficManager.dsl().select()
                    .ipAddressFrom()
                    .serverPort()
                    .protocol()
                    .txBytes()
                    .rxBytes()
                    .fromBaseTable().where().customerId().Eq(customerId).leAssetIdFrom().Eq(leAssetId)
                    .serverApplication().Eq(application)
                    .detectedService().Eq(detectedService)
                    .trafficAs().Eq(trafficAs)
                    .timestamp().Gte_And_Lte(startTs, endTs)
                    .getList();
        } catch (Exception e) {
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return psTrafficList;
    }

    /*@Override
    public List<PSTraffic> readByAppAsClientAndServiceFamilyForTSRange(String customerId, String leAssetDocIdFrom, String application, String trafficAs, Long startTs, Long endTs) throws ITAMCassandraException {
        List<PSTraffic> psTrafficList = null;
        try {
            psTrafficList = psTrafficManager.dsl().select()
                    .ipAddressFrom()
                    .serverPort()
                    .protocol()
                    .txBytes()
                    .rxBytes()
                    .fromBaseTable().where().customerId().Eq(customerId).leAssetDocIdFrom().Eq(leAssetDocIdFrom)
                    .serverApplication().Eq(application)
                    .trafficAs().Eq(trafficAs)
                    .timestamp().Gte_And_Lte(startTs, endTs)
                    .getList();
        } catch (Exception e) {
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return psTrafficList;
    }*/
}
