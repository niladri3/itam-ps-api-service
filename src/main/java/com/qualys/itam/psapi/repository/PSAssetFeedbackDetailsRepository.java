package com.qualys.itam.psapi.repository;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;


public interface PSAssetFeedbackDetailsRepository  {

    AssetFeedbackDetails getAssetFeedbackDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;

}
