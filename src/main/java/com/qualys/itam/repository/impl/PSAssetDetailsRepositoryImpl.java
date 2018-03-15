package com.qualys.itam.repository.impl;

import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
//import com.qualys.itam.psapi.config.ITAMApiMonitoringConfig;
import com.qualys.itam.psapi.util.CollectionUtils;
import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.repository.PSAssetDetailsRepository;
import com.qualys.itam.schema.dto.AssetDetailsAllDTO;
import com.qualys.itam.schema.dto.psa.PSAssetDetails;
import info.archinnov.achilles.generated.manager.PSAssetDetails_Manager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class PSAssetDetailsRepositoryImpl extends CassandraCRUDRepositoryImpl<PSAssetDetails> implements PSAssetDetailsRepository {

    @Autowired
    private PSAssetDetails_Manager psAssetDetailsManager;

    //@Autowired
    //private ITAMApiMonitoringConfig monitoringConfig;

    @Override
    public List<PSAssetDetails> getByleAssetIds(long customerId, String leId, List<String> leAssetIds) throws ITAMCassandraException {

        List<PSAssetDetails> PSAssetDetailsList = new ArrayList<>();

        if (CollectionUtils.isNullOrEmpty(leAssetIds)) {
            return PSAssetDetailsList;
        }


        try {
            PSAssetDetailsList = this.psAssetDetailsManager.
                    dsl().select().customerId().leAssetId()
                    .psAssetuuid()
                    .activity().allColumns()
                    .asset().allColumns()
                    .hardware().allColumns()
                    .fromBaseTable().where().customerId().Eq(customerId).leId().Eq(leId).leAssetId().IN(leAssetIds.toArray(new String[leAssetIds.size()])).getList();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
        return PSAssetDetailsList;
    }


    @Override
    public PSAssetDetails getByleAssetId(long customerId, String leId, String leAssetId) throws ITAMCassandraException {
        try {
            return this.psAssetDetailsManager.dsl().select().
                    customerId(). leAssetId()
                    .psAssetuuid()
                    .fromBaseTable().where()
                    .customerId().Eq(customerId).leId().Eq(leId).leAssetId().Eq(leAssetId).getOne();
        } catch (Exception e) {
            //monitoringConfig.getCassandraReadExceptionMeter().mark();
            throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
        }
    }

}
