package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.PreparedStatement;
import com.datastax.driver.core.querybuilder.Update;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetDetails;
import com.qualys.itam.ps.common.schema.es.Asset;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.exception.ITAMDatabaseException;

import java.util.EnumMap;
import java.util.Map;


public interface PSAssetDetailsRepository  {

    AssetDetails getByCustUUIDAndAssetUUID(String customerUUID, String assetUUID) throws ITAMCassandraException;


    AssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String assetUUID) throws ITAMDatabaseException;

    AssetDetails getPSAssetMergeHistory(String customerUUID, String assetUUID) throws ITAMCassandraException;

    AssetDetails getAssetScannerDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;

    /*
    List<PSTraffic> getPSAssetDetailsTraffic(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSAssetDetails getPSAssetDetailsDestPortServicesTrafficLatest(long customerId, String leid, String leAssetId) throws ITAMDatabaseException;

    PSTraffic getPSAssetDetailsDestPortServicesTrafficForTimeStamp(long customerId, String leid, String leAssetId, Long timestamp) throws ITAMDatabaseException;
    */

    AssetDetails getAssetAttributes(String customerUUID, String assetUUID) throws ITAMCassandraException;

    AssetDetails getAssetDetailsForMigration(String customerUUID , String assetUUID) throws ITAMCassandraException;

    AssetDetails getAssetDetailsForTrafficSummary(String customerUUID, String assetUUID) throws ITAMCassandraException;
    AssetDetails getAssetActivationDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;
    String assetDetailsTableName="ps_asset_details";
    String[] partitionKeys={"customerUUID","assetUUID"};
    Map<Queries, PreparedStatement> preparedStatementMap=new EnumMap(Queries.class);
    //where clause
    Update.Where where();
    //udts
    PreparedStatement updateInterfaces();
    PreparedStatement updateMergeHistory();
    PreparedStatement updateMigrateHistory();
    PreparedStatement updateUsers();
    PreparedStatement updateAssetUDT();
    PreparedStatement updateInventory();
    //discovery data
    PreparedStatement updateLastSeen();
    PreparedStatement updateFirstSeen();
    PreparedStatement updateLeId();
    //flags
    PreparedStatement updateIsDeleted();
    PreparedStatement updateIsVisible();
    PreparedStatement updateIsInventory();
    //catalog data
    PreparedStatement updateOS();
    PreparedStatement updateOSes();
    PreparedStatement updateOSIds();
    PreparedStatement updateOSUnmappedIds();
    PreparedStatement updateHW();
    PreparedStatement updateHWs();
    PreparedStatement updateHWIds();
    PreparedStatement updateHWUnmappedIds();
    PreparedStatement updateOpenPorts();
    PreparedStatement updateServiceIds();
    PreparedStatement updateUnmappedServiceIds();
    PreparedStatement updateUnmappedId();
    //modification data
    PreparedStatement updateLastModifiedDate();
    PreparedStatement updateLastModifiedBy();
    PreparedStatement updateActivatedModules();
    PreparedStatement updateActivatedIps();
    enum Queries{
        UPDATE_INTERFACES,
        UPDATE_ASSET_MERGE_HISTORY,
        UPDATE_ASSET_MIGRATE_HISTORY,
        UPDATE_INVENTORY,
        UPDATE_ASSET,
        UPDATE_USERS,
        UPDATE_LASTSEEN,
        UPDATE_FIRSTSEEN,
        UPDATE_LEID,
        UPDATE_ISDELETED,
        UPDATE_ISVISIBLE,
        UPDATE_ISINVENTORY,
        UPDATE_OS,
        UPDATE_OSES,
        UPDATE_OSIDS,
        UPDATE_OSUNMAPPEDIDS,
        UPDATE_HW,
        UPDATE_HWs,
        UPDATE_HWIDS,
        UPDATE_HWUNMAPPEDIDS,
        UPDATE_OPENPORTS,
        UPDATE_SERVICEIDS,
        UPDATE_SERVICEUNMAPPEDIDS,
        UPDATE_UNMAPPEID,
        UPDATE_LASTMODIFIEDDATE,
        UPDATE_LASTMODIFIEDBY,
        UPDATE_ACTIVATED_MODULES,
        UPDATE_ACTIVATED_IPS;
    }
}