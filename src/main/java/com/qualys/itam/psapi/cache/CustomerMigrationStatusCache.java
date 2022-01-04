package com.qualys.itam.psapi.cache;

import com.qualys.itam.cache.caches.KeyValueCache;
import com.qualys.itam.cache.config.CacheConfiguration;
import com.qualys.platform.client.commands.Command;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 *  * A cache to store Customer vs Migration status information.
 *  * <p>
 *  * A single key value will interpret the key as Customer UUID and its corresponding Status like In_Progress,Completed,Not_Started
 *  * <p>
 *  * Each Put will be followed with a TTL time , expiration of which will discard the key from the cache.
 */

@Component
public class CustomerMigrationStatusCache extends KeyValueCache {

    private final String CACHE_KEY_SEPARATOR = "_";

    private final String APP_PREFIX = "ITAMPS";

    private final String CUSTOMER_MIGRATION_STATUS = APP_PREFIX + CACHE_KEY_SEPARATOR + "ASSET_MIGRATION_STATUS" + CACHE_KEY_SEPARATOR;

    @Autowired
    public CustomerMigrationStatusCache(Command command, CacheConfiguration cacheConfiguration) {
        super(command, cacheConfiguration);
    }
    
    @Override
    protected String getKey(String customerUUID) {
        return CUSTOMER_MIGRATION_STATUS + customerUUID;
    }

}
