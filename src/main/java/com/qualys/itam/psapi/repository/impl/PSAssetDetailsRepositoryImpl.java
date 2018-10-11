package com.qualys.itam.psapi.repository.impl;

import com.datastax.driver.core.ConsistencyLevel;
import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.ps.common.schema.dto.PSAssetDetails;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.config.ITAMPSApiMonitoringConfig;
import com.qualys.itam.psapi.repository.PSAssetDetailsRepository;
import com.qualys.itam.psapi.util.CollectionUtils;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@Repository
@Slf4j
public class PSAssetDetailsRepositoryImpl extends CassandraCRUDRepositoryImpl<PSAssetDetails> implements PSAssetDetailsRepository {

    @Autowired
    private PSAssetDetails_Manager psAssetDetailsManager;
    @Autowired
    private ITAMPSApiMonitoringConfig monitoringConfig;

    @Override
    public List<PSAssetDetails> getByCustLeIdAndLeAssetIds(String customerUUID, List<String> leAssetIds) throws ITAMCassandraException {

        List<PSAssetDetails> PSAssetDetailsList = new ArrayList<>();

        if (CollectionUtils.isNullOrEmpty(leAssetIds)) {
            return PSAssetDetailsList;
        }

        try {
            PSAssetDetailsList = this.psAssetDetailsManager.
                    dsl().select().customerUUID().leAssetId()
                    .leId()
                    .lastSeen()
                    .firstSeen()
                    .lastModifiedDate()
                    .users()
                    .interfaces()
                    .activity().allColumns()
                    .inventory().allColumns()
                    .asset().allColumns()
                    .hardware().allColumns()
                    .operatingSystem().allColumns()
                    .fromBaseTable().where().customerUUID().Eq(customerUUID).leAssetId().IN(leAssetIds.toArray(new String[leAssetIds.size()])).getList();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return PSAssetDetailsList;
    }

    @Override
    public PSAssetDetails getByCustUUIDAndLeAssetId(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.
                    dsl().select().customerUUID().leAssetId()
                    .leId()
                    .lastSeen()
                    .firstSeen()
                    .lastModifiedDate()
                    .users()
                    .interfaces()
                    .activity().allColumns()
                    .inventory().allColumns()
                    .asset().allColumns()
                    .hardware().allColumns()
                    .operatingSystem().allColumns()
                    .fromBaseTable().where().customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }

    }


    /**
     * Method to get assetIds data in batch with Threads
     *
     * @param customerUUID
     * @param leAssetIds
     * @param batchSize
     * @return
     * @throws ITAMCassandraException
     */
    @Override
    public List<PSAssetDetails> getByLeAssetIdsWithBatch(String customerUUID, List<String> leAssetIds, int batchSize) throws ITAMCassandraException {
        List<PSAssetDetails> assetDetailsDTOList = new ArrayList<>();
        if (CollectionUtils.isNullOrEmpty(leAssetIds)) {
            return assetDetailsDTOList;
        }
        try {
            ExecutorService executorService = Executors.newFixedThreadPool(30);
            int start = 0;
            int end = batchSize >= leAssetIds.size() ? leAssetIds.size() : batchSize;
            List<Callable<List<String>>> callables = new ArrayList<>();
            List<List<String>> assetIdsSubListHolder = new ArrayList<>();
            while (start < end) {
                // create sublists and add into assetIdsSubListHolder
                assetIdsSubListHolder.add(new ArrayList<>(leAssetIds.subList(start, end)));
                start = end;
                end = end + batchSize >= leAssetIds.size() ? leAssetIds.size() : end + batchSize;
            }
            // add each sublist into callable
            for (List<String> subList : assetIdsSubListHolder) {
                callables.add(() -> {
                    try {
                        // fetching records from Cassandra with default consistency level LOCAL_QUORUM
                        assetDetailsDTOList.addAll(this.psAssetDetailsManager
                                .dsl().select().customerUUID().leAssetId()
                                .leId()
                                .lastSeen()
                                .firstSeen()
                                .lastModifiedDate()
                                .users()
                                .interfaces()
                                .activity().allColumns()
                                .inventory().allColumns()
                                .asset().allColumns()
                                .hardware().allColumns()
                                .operatingSystem().allColumns()
                                .fromBaseTable().where().customerUUID().Eq(customerUUID).leAssetId().IN(subList.toArray(new String[subList.size()])).getList());
                    } catch (Exception e) {
                        try {
                            log.error("Error in fetching data from Cassandra '{}'", e.getMessage());
                            log.error("Retrying fetch records with less Consistency level LOCAL_ONE");
                            // in case of error, fetch the records with lower consistency level LOCAL_ONE
                            assetDetailsDTOList.addAll(this.psAssetDetailsManager
                                    .dsl().select().customerUUID().leAssetId()
                                    .leId()
                                    .lastSeen()
                                    .firstSeen()
                                    .lastModifiedDate()
                                    .users()
                                    .interfaces()
                                    .activity().allColumns()
                                    .inventory().allColumns()
                                    .asset().allColumns()
                                    .hardware().allColumns()
                                    .operatingSystem().allColumns()
                                    .fromBaseTable().where().customerUUID().Eq(customerUUID).leAssetId().IN(subList.toArray(new String[subList.size()]))
                                    .withConsistencyLevel(ConsistencyLevel.LOCAL_ONE).getList());
                        } catch (Exception e1) {
                            log.error("Error in fetching data from Cassandra with consistency level LOCAL_ONE also", e1);
                        }
                    }
                    log.debug("Fetched Size: " + assetDetailsDTOList.size());
                    return null;
                });
            }
            // process on individual sublist
            executorService.invokeAll(callables);
            log.info("Fetch From Cassandra with batch Complete");
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return assetDetailsDTOList;
    }



    @Override
    public PSAssetDetails getPSAssetDetails(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .customerUUID()
                    //.assetId()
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
                    //.sourcePorts()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSAssetDetails getPSAssetDetailsAssetSummary(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .customerUUID()
                    //.assetId()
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
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public PSAssetDetails getPSAssetDetailsSystemInformation(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .operatingSystem().allColumns()
                    .hardware().allColumns()
                    .users()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }


    @Override
    public PSAssetDetails getPSAssetDetailsNetworkInformation(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .interfaces()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }



    @Override
    public PSAssetDetails getPSAssetDetailsOpenPorts(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select().openPorts()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSAssetDetails getPSAssetMergeHistory(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .assetMergeHistory()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

    @Override
    public PSAssetDetails getAssetScannerDetails(String customerUUID, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select()
                    .assetMigrateHistory()
                    .fromBaseTable().where()
                    .customerUUID().Eq(customerUUID).leAssetId().Eq(leAssetId).getOne();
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

