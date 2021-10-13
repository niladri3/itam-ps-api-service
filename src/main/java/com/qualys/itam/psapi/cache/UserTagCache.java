package com.qualys.itam.psapi.cache;

import com.qualys.itam.cache.caches.KeyValueCache;
import com.qualys.itam.cache.config.CacheConfiguration;
import com.qualys.libraries.dynomite.client.DynomiteClient;
import com.qualys.platform.client.commands.Command;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 *  * A cache to store User vs scoped tag information.
 *  * <p>
 *  * A single key value will interpret the key as User UUID and its corresponding Scoped Tag Ids
 *  * <p>
 *  * Each Put will be followed with a TTL time , expiration of which will discard the key from the cache.
 */

@Component
public class UserTagCache extends KeyValueCache {

    private final String CACHE_KEY_SEPARATOR = "_";

    private final String APP_PREFIX = "ITAM";

    private final String USER_SCOPED_TAG_PREFIX = APP_PREFIX + CACHE_KEY_SEPARATOR + "USER_TAG" + CACHE_KEY_SEPARATOR;

    @Autowired
    public UserTagCache(Command command, CacheConfiguration cacheConfiguration) {
        super(command, cacheConfiguration);
    }
    
    @Override
    protected String getKey(String userUUID) {
        return USER_SCOPED_TAG_PREFIX + userUUID;
    }

}
