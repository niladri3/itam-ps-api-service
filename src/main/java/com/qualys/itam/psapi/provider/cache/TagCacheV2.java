package com.qualys.itam.psapi.provider.cache;

import com.qualys.itam.ps.common.cache.caches.CacheConfiguration;
import com.qualys.itam.ps.common.cache.caches.KeyValueCache;
import com.qualys.platform.client.commands.Command;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * A cache to store User vs scoped tag information.
 * <p>
 * A single key value will interpret the key as User UUID and its corresponding Scoped Tag Ids
 * <p>
 * Each Put will be followed with a TTL time , expiration of which will discard the key from the cache.
 */

@Component
public class TagCacheV2 extends KeyValueCache {

    private final String CACHE_KEY_SEPARATOR = "_";

    private final String APP_PREFIX = "ITAMPS";

    private final String USER_SCOPED_TAG_PREFIX = APP_PREFIX + CACHE_KEY_SEPARATOR + "TAG_CACHE" + CACHE_KEY_SEPARATOR;

    @Autowired
    public TagCacheV2(Command command, CacheConfiguration cacheConfiguration) {
        super(command, cacheConfiguration);
    }

    @Override
    protected String getKey(String tagId) {
        return USER_SCOPED_TAG_PREFIX + tagId;
    }

}
