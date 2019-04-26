package com.qualys.itam.psapi.service.util;

import com.qualys.itam.cache.config.CacheConfiguration;
import com.qualys.itam.cache.exception.ITAMCacheException;
import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.psapi.service.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AssetFeedbackUtils {
    @Autowired
    private CacheConfiguration cacheConfiguration;

    @Autowired
    private AssetFeedbackCache assetFeedbackCache;

    public void updatingFeedbackWithRetryMechnism(String assetUUID, String status) {

        cacheConfiguration.getRetryTemplate().execute(retryContext -> {
            // updating cache for given asset
            assetFeedbackCache.put(assetUUID, status);
           return false;

        });

    }

}
