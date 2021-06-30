package com.qualys.itam.psapi.repository.impl;

import com.datastax.driver.core.PreparedStatement;
import com.datastax.driver.core.Session;
import com.datastax.driver.core.querybuilder.Update;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;

import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import javax.annotation.PostConstruct;


import static com.datastax.driver.core.querybuilder.QueryBuilder.*;
import static com.datastax.driver.core.querybuilder.QueryBuilder.bindMarker;


@Repository
@Slf4j
public class PSAssetDetailsRepositoryImpl implements PSAssetDetailsRepository {

    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Autowired
    AssetDetailsAccessor assetDetailsAccessor;

    @Autowired
    @Qualifier("CassandraSession")
    Session session;

    @PostConstruct
    void init(){
        this.createdAssetPreparedStatementMap();
    }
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

            return assetDetailsAccessor.getNetworkInformationForAssetActivation(customerUUID,assetUUID).one();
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
    @Override
    public AssetDetails getAssetActivationDetails(String customerUUID, String assetUUID) throws ITAMCassandraException{
        try {
            return assetDetailsAccessor.getAssetActivationDetails(customerUUID,assetUUID).one();
            // return null;
        } catch (Exception e) {
            monitoringConfig.getCassExceptionTagCounter().increment("getAssetDetailsForTrafficSummary");
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public Update.Where where(){
        return update(assetDetailsTableName).where(eq(partitionKeys[0],bindMarker()))
                .and(eq(partitionKeys[1],bindMarker()));
    }
    @Override
    public PreparedStatement updateInterfaces() {
        return session.prepare(where().with(set("interfaces",bindMarker())));
    }
    @Override
    public PreparedStatement updateActivatedModules() {
        return session.prepare(where().with(set("activatedformodules",bindMarker())));
    }
    @Override
    public PreparedStatement updateActivatedIps(){
        return session.prepare(where().with(set("activatedIps",bindMarker())));
    }
    @Override
    public PreparedStatement updateMergeHistory() {
        return session.prepare(where().with(set("assetmergehistory",bindMarker())));
    }

    @Override
    public PreparedStatement updateMigrateHistory() {
        return session.prepare(where().with(set("assetmigratehistory",bindMarker())));
    }

    @Override
    public PreparedStatement updateUsers() {
        return session.prepare(where().with(set("users",bindMarker())));
    }

    @Override
    public PreparedStatement updateAssetUDT() {
        return session.prepare(where().with(set("asset",bindMarker())));
    }

    @Override
    public PreparedStatement updateInventory() {
        return session.prepare(where().with(set("inventory",bindMarker())));
    }

    @Override
    public PreparedStatement updateLastSeen() {
        return session.prepare(where().with(set("lastseen",bindMarker())));
    }

    @Override
    public PreparedStatement updateFirstSeen() {
        return session.prepare(where().with(set("firstseen",bindMarker())));
    }

    @Override
    public PreparedStatement updateLeId() {
        return session.prepare(where().with(set("leid",bindMarker())));
    }

    @Override
    public PreparedStatement updateIsDeleted() {
        return session.prepare(where().with(set("isdeleted",bindMarker())));
    }

    @Override
    public PreparedStatement updateIsVisible() {
        return session.prepare(where().with(set("isvisible",bindMarker())));
    }

    @Override
    public PreparedStatement updateIsInventory() {
        return session.prepare(where().with(set("isinventory",bindMarker())));
    }

    @Override
    public PreparedStatement updateOS() {
        return session.prepare(where().with(set("operatingsystem",bindMarker())));
    }

    @Override
    public PreparedStatement updateOSes() {
        return session.prepare(where().with(set("operatingsystems",bindMarker())));
    }

    @Override
    public PreparedStatement updateOSIds() {
        return session.prepare(where().with(set("osids",bindMarker())));
    }

    @Override
    public PreparedStatement updateOSUnmappedIds() {
        return session.prepare(where().with(set("osunmappedids",bindMarker())));
    }

    @Override
    public PreparedStatement updateHW() {
        return session.prepare(where().with(set("hardware",bindMarker())));
    }

    @Override
    public PreparedStatement updateHWs() {
        return session.prepare(where().with(set("hardwares",bindMarker())));
    }

    @Override
    public PreparedStatement updateHWIds() {
        return session.prepare(where().with(set("hwids",bindMarker())));
    }

    @Override
    public PreparedStatement updateHWUnmappedIds() {
        return session.prepare(where().with(set("hwunmappedids",bindMarker())));
    }

    @Override
    public PreparedStatement updateOpenPorts() {
        return session.prepare(where().with(set("openports",bindMarker())));
    }

    @Override
    public PreparedStatement updateServiceIds() {
        return session.prepare(where().with(set("serviceids",bindMarker())));
    }

    @Override
    public PreparedStatement updateUnmappedServiceIds() {
        return session.prepare(where().with(set("serviceunmappedids",bindMarker())));
    }

    @Override
    public PreparedStatement updateUnmappedId() {
        return session.prepare(where().with(set("unmappedid",bindMarker())));
    }

    @Override
    public PreparedStatement updateLastModifiedDate() {
        return session.prepare(where().with(set(quote("lastModifiedDate"),bindMarker())));
    }

    @Override
    public PreparedStatement updateLastModifiedBy() {
        return session.prepare(where().with(set("lastmodifiedby",bindMarker())));
    }
    private void createdAssetPreparedStatementMap(){
        preparedStatementMap.put(Queries.UPDATE_ASSET,updateAssetUDT());
        preparedStatementMap.put(Queries.UPDATE_INVENTORY,updateInventory());
        preparedStatementMap.put(Queries.UPDATE_ASSET_MERGE_HISTORY,updateMergeHistory());
        preparedStatementMap.put(Queries.UPDATE_ASSET_MIGRATE_HISTORY,updateMigrateHistory());
        preparedStatementMap.put(Queries.UPDATE_INTERFACES,updateInterfaces());
        preparedStatementMap.put(Queries.UPDATE_USERS,updateUsers());
        preparedStatementMap.put(Queries.UPDATE_FIRSTSEEN,updateFirstSeen());
        preparedStatementMap.put(Queries.UPDATE_LASTSEEN,updateLastSeen());
        preparedStatementMap.put(Queries.UPDATE_LEID,updateLeId());

        preparedStatementMap.put(Queries.UPDATE_HW,updateHW());
        preparedStatementMap.put(Queries.UPDATE_HWs,updateHWs());
        preparedStatementMap.put(Queries.UPDATE_HWIDS,updateHWIds());
        preparedStatementMap.put(Queries.UPDATE_HWUNMAPPEDIDS,updateHWUnmappedIds());

        preparedStatementMap.put(Queries.UPDATE_OS,updateOS());
        preparedStatementMap.put(Queries.UPDATE_OSES,updateOSes());
        preparedStatementMap.put(Queries.UPDATE_OSIDS,updateOSIds());
        preparedStatementMap.put(Queries.UPDATE_OSUNMAPPEDIDS,updateOSUnmappedIds());

        preparedStatementMap.put(Queries.UPDATE_OPENPORTS,updateOpenPorts());
        preparedStatementMap.put(Queries.UPDATE_SERVICEIDS,updateServiceIds());
        preparedStatementMap.put(Queries.UPDATE_SERVICEUNMAPPEDIDS,updateUnmappedServiceIds());

        preparedStatementMap.put(Queries.UPDATE_LASTMODIFIEDDATE,updateLastModifiedDate());
        preparedStatementMap.put(Queries.UPDATE_LASTMODIFIEDBY,updateLastModifiedBy());

        preparedStatementMap.put(Queries.UPDATE_UNMAPPEID,updateUnmappedId());

        preparedStatementMap.put(Queries.UPDATE_ISDELETED,updateIsDeleted());
        preparedStatementMap.put(Queries.UPDATE_ISVISIBLE,updateIsVisible());
        preparedStatementMap.put(Queries.UPDATE_ISINVENTORY,updateIsInventory());
        preparedStatementMap.put(Queries.UPDATE_ACTIVATED_MODULES,updateActivatedModules());
        preparedStatementMap.put(Queries.UPDATE_ACTIVATED_IPS,updateActivatedIps());
    }
}

