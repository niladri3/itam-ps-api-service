package com.qualys.itam.psapi.repository;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.ResultSetFuture;
import com.qualys.itam.datastore.cassandra.repository.CRUDRepository;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetFeedbackDetails;
import com.qualys.itam.psapi.cassandra.exception.ITAMCassandraException;
import com.qualys.itam.schema.dto.CassandraID;


public interface PSAssetFeedbackDetailsRepository  {

    AssetFeedbackDetails getAssetFeedbackDetails(String customerUUID, String assetUUID) throws ITAMCassandraException;

}
