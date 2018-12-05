package com.qualys.itam.psapi.service.cache.impl;

import com.qualys.itam.cache.repository.impl.CacheRepositoryImpl;
import com.qualys.itam.psapi.service.cache.CacheService;
import com.qualys.itam.psapi.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.reflections.Reflections;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * Created by sbihade on 12/05/2018.
 */
@Service
@Slf4j
public class CacheServiceImpl implements CacheService {

    private Map<String, Object> cacheRepositoryMap = new HashMap<>();

    @Autowired
    private ApplicationContext applicationContext;

    @PostConstruct
    public void configure() {
        Reflections reflections = new Reflections("com.qualys.itam.ps.common.cache.caches");
        Set<Class<? extends CacheRepositoryImpl>> allClasses = reflections.getSubTypesOf(CacheRepositoryImpl.class);
        if (allClasses != null) {
            for (Class<? extends Object> clazz : allClasses) {
                cacheRepositoryMap.put(clazz.getSimpleName(), applicationContext.getBean(clazz));
            }
        }
    }

    @Override
    public List<String> cleanAll() {
        if (cacheRepositoryMap.size() <= 0 || CollectionUtils.isNullOrEmpty(cacheRepositoryMap.keySet())) {
            log.error("No ITAM PS cache is present for cleanup.");
            return new ArrayList<>();
        }
        log.info("Cache Cleanup started");
        List<String> cleanedCaches = new ArrayList<>();
        CacheRepositoryImpl cacheRepositoryImpl;
        int count = 0;
        for (Map.Entry<String, Object> cacheEntry : cacheRepositoryMap.entrySet()) {
            cacheRepositoryImpl = (CacheRepositoryImpl) cacheEntry.getValue();
            log.info("----------[{}]----------", ++count);
            log.info("Cleaning cache [{}]. Count before cleaning [{}].", cacheEntry.getKey(), cacheRepositoryImpl.size());
            cacheRepositoryImpl.deleteCache();
            log.info("Cache [{}] cleaned. Count after cleaning [{}].", cacheEntry.getKey(), cacheRepositoryImpl.size());
            cleanedCaches.add(cacheEntry.getKey() + " = " + cacheRepositoryImpl.size());
        }
        log.info("Cache Cleanup finished");
        return cleanedCaches;
    }

    @Override
    public List<String> getAllCount() {
        if (cacheRepositoryMap.size() <= 0 || CollectionUtils.isNullOrEmpty(cacheRepositoryMap.keySet())) {
            log.error("No ITAM PS cache is present for finding count.");
            return new ArrayList<>();
        }
        CacheRepositoryImpl cacheRepositoryImpl;
        List<String> cacheNameCountList = new ArrayList<>();
        for (Map.Entry<String, Object> cacheEntry : cacheRepositoryMap.entrySet()) {
            cacheRepositoryImpl = (CacheRepositoryImpl) cacheEntry.getValue();
            cacheNameCountList.add(cacheEntry.getKey() + " = " + cacheRepositoryImpl.size());
        }
        return cacheNameCountList;
    }
}
