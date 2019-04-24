package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.datastore.cassandra.repository.impl.CassandraCRUDRepositoryImpl;
import com.qualys.itam.ps.common.schema.dto.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.code.CassandraErrorCode;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.psapi.repository.PSAssetFeedbackDetailsRepository;
import info.archinnov.achilles.generated.manager.AssetFeedbackDetails_Manager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;


@Repository
@Slf4j
public class PSAssetFeedbackDetailsRepositoryImpl extends CassandraCRUDRepositoryImpl<AssetFeedbackDetails> implements PSAssetFeedbackDetailsRepository {

    @Autowired
    private AssetFeedbackDetails_Manager psAssetFeedbackDetailsManager;

    public AssetFeedbackDetails getAssetFeedbackDetails(String customerUUID, String assetUUID) throws ITAMCassandraException {

     try {
         return this.psAssetFeedbackDetailsManager.dsl().select()
                 .customerUUID()
                 .assetUUID()
                 .agrees()
                 .isNew()
                 .suggestedInfo().allColumns()
                 .systemInfo().allColumns()
                 .pCap().allColumns()
                 .submittedOn()
                 .fromBaseTable().where().customerUUID().Eq(customerUUID).assetUUID().Eq(assetUUID).getOne();

     }catch (Exception e){
         log.error("error occurred while fetching feedback status for customerUUID [{}] and assetUUID [{}] and error msg [{}]",customerUUID, assetUUID, e);
         throw new ITAMCassandraException(CassandraErrorCode.CASSANDRA_READ_EXCEPTION, e);
     }

    }
}
