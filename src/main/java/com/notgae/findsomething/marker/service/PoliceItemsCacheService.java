package com.notgae.findsomething.marker.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class PoliceItemsCacheService {

    private static final String CACHE_NAME = "policeItems";

    private final CacheManager cacheManager;

    public void evictAll() {
        Cache cache = cacheManager.getCache(CACHE_NAME);
        if (cache != null) {
            cache.clear();
        }
    }

    public void evictIfStationsChanged(Set<Long> stationIds) {
        if (stationIds != null && !stationIds.isEmpty()) {
            evictAll();
        }
    }
}
