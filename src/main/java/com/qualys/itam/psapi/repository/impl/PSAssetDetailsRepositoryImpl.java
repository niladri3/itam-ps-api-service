package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
//import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
import com.qualys.itam.schema.dto.psa.PSTraffic;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import info.archinnov.achilles.generated.manager.PSTraffic_Manager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


@Repository
public class PSAssetDetailsRepositoryImpl extends CassandraCRUDRepositoryImpl<PSAssetDetails> implements PSAssetDetailsRepository {

    @Autowired
    private PSAssetDetails_Manager psAssetDetailsManager;

    @Autowired
    private PSTraffic_Manager psTrafficManager;

    /*
    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;
    */


    /*
    @Override
    public List<PSAssetDetails> getByCustLeIdAndLeAssetIds(long customerId, Map<String, String> LeIdLeAssetIdsMap) throws ITAMCassandraException {

        List<PSAssetDetails> PSAssetDetailsList = new ArrayList<>();

        if (LeIdLeAssetIdsMap == null || LeIdLeAssetIdsMap.isEmpty()) {
            return PSAssetDetailsList;
        }


        try {
            PSAssetDetailsList = this.psAssetDetailsManager.
                    dsl().select().customerId().assetId()
                    .assetUUID()
                    .activity().allColumns()
                    .asset().allColumns()
                    .hardware().allColumns()
                    .operatingSystem().allColumns()
                    .fromBaseTable().where().customerId().Eq(customerId).assetId().IN(assetIds.toArray(new Long[assetIds.size()])).getList();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return PSAssetDetailsList;
    }
    */


    @Override
    public PSAssetDetails getPSAssetDetails(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .customerId()
                    .assetId()
                    .assetUUID()
                    .leId()
                    .leAssetId()
                    .firstSeen()
                    .lastSeen()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .asset().allColumns()
                    .users()
                    .interfaces()
                    .sourcePorts()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSAssetDetails getPSAssetDetailsAssetSummary(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .customerId()
                    .assetId()
                    .assetUUID()
                    .leId()
                    .leAssetId()
                    .firstSeen()
                    .lastSeen()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .asset().allColumns()
                    .interfaces()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public PSAssetDetails getPSAssetDetailsSystemInformation(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .users()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public PSAssetDetails getPSAssetDetailsNetworkInformation(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .interfaces()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public PSAssetDetails getPSAssetDetailsOpenPorts(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .sourcePorts()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psTrafficManager.dsl().select()
                    .timestamp()
                    .rxBytes()
                    .txBytes()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).orderByTimestampDescending().limit(20).getList();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .rxBytes()
                    .txBytes()
                    .destPorts()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMCassandraException {
        try {
            return this.psTrafficManager.dsl().select()
                    .rxBytes()
                    .txBytes()
                    .destPorts()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leid).leAssetId().Eq(leAssetId).timestamp().Eq(timestamp).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

}

