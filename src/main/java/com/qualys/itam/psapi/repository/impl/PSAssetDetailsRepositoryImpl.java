package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;

import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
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

            return  assetDetailsAccessor.getByCustUUIDAndAssetUUID(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getByCustUUIDAndAssetUUID");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }

    }



    @Override
    public AssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {

            return assetDetailsAccessor.getPSAssetDetailsAssetSummary(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getPSAssetDetailsAssetSummary");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String assetUUId) throws ITAMCassandraException {
        try {

            return assetDetailsAccessor.getPSAssetDetailsSystemInformation(customerUUID,assetUUId).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getPSAssetDetailsSystemInformation");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {

            return assetDetailsAccessor.getPSAssetDetailsNetworkInformation(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getPSAssetDetailsNetworkInformation");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public AssetDetails getPSAssetMergeHistory(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {

           return assetDetailsAccessor.getPSAssetMergeHistory(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getPSAssetMergeHistory");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {

            return assetDetailsAccessor.getAssetScannerDetails(customerUUID,assetUUID).one();
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getAssetScannerDetails");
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

    @Override
    public AssetDetails getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) throws ITAMCassandraException {
        try {

            /*return assetDetailsAccessor.getAssetScannerDetails(customerUUID,assetUUID).one();*/

            return assetDetailsAccessor.getAssetDetailsForTrafficSummary(customerUUID,assetUUID).one();
           // return null;
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getAssetDetailsForTrafficSummary");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

}

