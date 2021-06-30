package com.qualys.itam.psapi.manager;

import com.datastax.driver.mapping.Mapper;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetActivationResponse;
import com.qualys.itam.ps.common.schema.datastax.tables.AssetIPActivationMapping;
import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.FeedbackDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.TrafficDetailsAccessor;

public interface MappingManagerRepo {
    AssetDetailsAccessor getAssetDetailsAccessor();
    //TrafficDetailsAccessor getTrafficDetailsAccessor();
    FeedbackDetailsAccessor getFeedbackDetailAccessor();
    Mapper<AssetActivationResponse> assetActivationResponseMapper();
    Mapper<AssetIPActivationMapping> AssetIPActivationMappingMapper();

}
