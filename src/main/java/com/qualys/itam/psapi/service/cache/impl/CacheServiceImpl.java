package com.qualys.itam.psapi.service.cache.impl;

import com.qualys.itam.cache.repository.impl.CacheRepositoryImpl;
import com.qualys.itam.psapi.service.cache.CacheService;
import com.qualys.itam.psapi.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.reflections.Reflections;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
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

    @Value("${spring.datasource.url}")
    private  String datasourceUrl;

    @PostConstruct
    public void configure() {
        log.info("datasource url is : [{}]",datasourceUrl);
        Reflections reflections = new Reflections("com.qualys.itam.ps.common.cache.caches");
        Set<Class<? extends CacheRepositoryImpl>> allClasses = reflections.getSubTypesOf(CacheRepositoryImpl.class);
        if (allClasses != null) {
            for (Class<? extends CacheRepositoryImpl> clazz : allClasses) {
                try {
                    Method method = clazz.getDeclaredMethod("getCacheName");
                    method.setAccessible(true);
                    CacheRepositoryImpl object=clazz.cast(applicationContext.getBean(clazz));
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
        if (cacheRepositoryMap.size() <= 0 || CollectionUtils.isNullOrEmpty(cacheRepositoryMap.keySet())) {
            log.error("No ITAM PS cache is present for cleanup.");
            return new ArrayList<>();
        }
        log.info("Cache Cleanup started");
        CacheRepositoryImpl cacheRepositoryImpl;
        int count = 0;
        for(String cacheToClean: cacheList){
            cacheRepositoryImpl = (CacheRepositoryImpl) cacheRepositoryMap.get(cacheToClean);
            if(cacheRepositoryImpl!=null) {
                try {
                    log.info("----------[{}]----------", ++count);
                    log.info("Cleaning cache [{}]. Count before cleaning [{}].", cacheToClean, cacheRepositoryImpl.size());
                    cacheRepositoryImpl.deleteCache();
                    log.info("Cache [{}] cleaned. Count after cleaning [{}].", cacheToClean, cacheRepositoryImpl.size());
                    cleanedCaches.add(cacheToClean + " = " + cacheRepositoryImpl.size());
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
