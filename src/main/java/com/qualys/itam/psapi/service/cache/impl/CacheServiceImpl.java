package com.qualys.itam.psapi.service.cache.impl;

import com.qualys.itam.ps.common.cache.caches.impl.CacheImpl;
import com.qualys.itam.psapi.service.cache.CacheService;
import lombok.extern.slf4j.Slf4j;
import org.reflections.Reflections;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.lang.reflect.Method;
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
        Set<Class<? extends CacheImpl>> allClasses = reflections.getSubTypesOf(CacheImpl.class);
        if (allClasses != null) {
            for (Class<? extends CacheImpl> clazz : allClasses) {
                try {
                    Method method = clazz.getDeclaredMethod("getCacheName");
                    method.setAccessible(true);
                    CacheImpl object=clazz.cast(applicationContext.getBean(clazz));
                    String cacheName = method.invoke(object).toString();
                    cacheRepositoryMap.put(cacheName, object);
                }catch (Exception e){
                    log.error("Error in configuring caches",e);
                }
            }
            }
        }

    @Override
    public List<String> cleanAll(String cacheNames) {
        List<String> cleanedCaches = new ArrayList<>();
        if(cacheNames==null || StringUtils.isEmpty(cacheNames)){
            cleanedCaches.add("Please provide cache names to be cleaned");
            return cleanedCaches ;
        }
        List<String> cacheList=Arrays.asList(cacheNames.split(","));
        if (cacheRepositoryMap.size() <= 0 || CollectionUtils.isEmpty(cacheRepositoryMap.keySet())) {
            log.error("No ITAM PS cache is present for cleanup.");
            return new ArrayList<>();
        }
        log.info("Cache Cleanup started");
        CacheImpl CacheImpl;
        int count = 0;
        for(String cacheToClean: cacheList){
            CacheImpl = (CacheImpl) cacheRepositoryMap.get(cacheToClean);
            if(CacheImpl!=null) {
                try {
                    log.info("----------[{}]----------", ++count);
                    log.info("Cleaning cache [{}]. Count before cleaning [{}].", cacheToClean, CacheImpl.size());
                    CacheImpl.deleteCache();
                    log.info("Cache [{}] cleaned. Count after cleaning [{}].", cacheToClean, CacheImpl.size());
                    cleanedCaches.add(cacheToClean + " = " + CacheImpl.size());
                } catch (Exception e) {
                    log.error("Error while cleaning cache [{}],", cacheToClean, e);
                }
            }else {
                cleanedCaches.add(cacheToClean + " = Doesn't exist,provide correct name");
            }
        }
        log.info("Cache Cleanup finished");
        return cleanedCaches;
    }

    @Override
    public List<String> getAllCount() {
        if (cacheRepositoryMap.size() <= 0 || CollectionUtils.isEmpty(cacheRepositoryMap.keySet())) {
            log.error("No ITAM PS cache is present for finding count.");
            return new ArrayList<>();
        }
        CacheImpl CacheImpl;
        List<String> cacheNameCountList = new ArrayList<>();
        for (Map.Entry<String, Object> cacheEntry : cacheRepositoryMap.entrySet()) {
            CacheImpl = (CacheImpl) cacheEntry.getValue();
            cacheNameCountList.add(cacheEntry.getKey() + " = " + CacheImpl.size());
        }
        return cacheNameCountList;
    }
}
