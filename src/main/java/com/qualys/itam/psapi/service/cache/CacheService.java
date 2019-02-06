package com.qualys.itam.psapi.service.cache;

import java.util.List;

/**
 * Created by sambhore on 10/15/2018.
 */
public interface CacheService {
    List<String> cleanAll(String cacheNames);
    List<String> getAllCount();
}
