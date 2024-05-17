package com.qualys.itam.psapi.cache;

import com.qualys.itam.ps.common.cache.caches.CacheConfiguration;
import com.qualys.itam.ps.common.cache.caches.impl.CacheImpl;
import com.qualys.itam.ps.common.cache.utils.ValueSerializer;
import com.qualys.platform.client.commands.Command;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author vsharma
 */
@Component
public class TagCache extends CacheImpl<String> {

    @PostConstruct
    public void init() {
        this.cacheName = config.getTagCacheName();
    }

    @Autowired
    private TagCache(Command command, ValueSerializer valueSerializer, CacheConfiguration cacheConfiguration) {
        super(command, valueSerializer, cacheConfiguration);
    }

    @Override
    protected String getCacheName() {
        return cacheName;
    }

    @Override
    protected Class getValueClass() {
        return String.class;
    }
}