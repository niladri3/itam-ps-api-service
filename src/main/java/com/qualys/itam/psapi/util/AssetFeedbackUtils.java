package com.qualys.itam.psapi.util;

import com.qualys.itam.ps.common.cache.caches.AssetFeedbackCache;
import com.qualys.itam.ps.common.cache.caches.CacheConfiguration;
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
