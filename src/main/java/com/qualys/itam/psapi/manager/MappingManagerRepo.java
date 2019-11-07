package com.qualys.itam.psapi.manager;

import com.qualys.itam.ps.datastore.accessors.AssetDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.FeedbackDetailsAccessor;
import com.qualys.itam.ps.datastore.accessors.TrafficDetailsAccessor;

public interface MappingManagerRepo {
    AssetDetailsAccessor getAssetDetailsAccessor();
    //TrafficDetailsAccessor getTrafficDetailsAccessor();
    FeedbackDetailsAccessor getFeedbackDetailAccessor();

}
