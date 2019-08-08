package com.qualys.itam.psapi.repository.impl;

import com.datastax.driver.core.ConsistencyLevel;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.util.CollectionUtils;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Repository;



@Repository
@Slf4j
public class PSAssetDetailsRepositoryImpl implements PSAssetDetailsRepository {

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    AssetDetailsAccessor assetDetailsAccessor;


    @Override
    public AssetDetails getByCustUUIDAndAssetUUID(String customerUUID, String assetUUID) throws ITAMCassandraException {

        try {
            /*return this.psAssetDetailsManager.
                    dsl().select().customerUUID().assetUUID()
                    .leId()
                    .lastSeen()
                    .firstSeen()
                    .lastModifiedDate()
                    .users()
                    .interfaces()
                    .inventory().allColumns()
                    .asset().allColumns()
                    .hardware().allColumns()
                    .operatingSystem().allColumns()
                    .fromBaseTable().where().customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();*/
            return  assetDetailsAccessor.getByCustUUIDAndAssetUUID(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }

    }



    @Override
    public AssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {
            /*return this.psAssetDetailsManager.dsl().select()
                    .customerUUID()
                    //.assetId()
                    .assetUUID()
                    .leId()
                    .assetUUID()
                    .firstSeen()
                    .lastSeen()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .asset().allColumns()
                    .interfaces()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();*/
            return assetDetailsAccessor.getPSAssetDetailsAssetSummary(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String assetUUId) throws ITAMCassandraException {
        try {
            /*return this.psAssetDetailsManager.dsl().select()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .users()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUId).getOne();*/
            return assetDetailsAccessor.getPSAssetDetailsSystemInformation(customerUUID,assetUUId).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {
            /*return this.psAssetDetailsManager.dsl().select()
                    .interfaces()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();*/
            return assetDetailsAccessor.getPSAssetDetailsNetworkInformation(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetMergeHistory(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {
            /*return this.psAssetDetailsManager.dsl().select()
                    .assetMergeHistory()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();*/
           return assetDetailsAccessor.getPSAssetMergeHistory(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {
            /*return this.psAssetDetailsManager.dsl().select()
                    .assetMigrateHistory()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();*/
            return assetDetailsAccessor.getAssetScannerDetails(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    /*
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
    */

}

