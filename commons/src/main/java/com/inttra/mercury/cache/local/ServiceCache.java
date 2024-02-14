package com.inttra.mercury.cache.local;

import com.google.common.cache.LoadingCache;
import com.google.inject.Singleton;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Singleton
@Slf4j
public class ServiceCache<K, V> {

    @Getter
    private final LoadingCache<K, Optional<V>> cache;

    @Getter
    private final String cacheName;

    public ServiceCache(LoadingCache<K, Optional<V>> cache, String cacheName) {
        this.cache = cache;
        this.cacheName = cacheName;
    }

    public Optional<V> getValue(final K key) {
        try {
            log.info("Getting value from {} by key {}", cacheName, key);
            return cache.get(key);
        } catch (ExecutionException e) {
            log.warn("Cannot get value.", e);
            throw new RuntimeException("Cannot get value.", e);
        }
    }

    public long size() {
        return cache.size();
    }

    public Optional<V> getIfPresent(final K key) {
        return cache.getIfPresent(key);
    }

}
