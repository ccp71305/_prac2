package com.inttra.mercury.cache;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.Metric;
import com.codahale.metrics.MetricSet;

import java.util.HashMap;
import java.util.Map;

import static com.codahale.metrics.MetricRegistry.name;

public class GuavaCacheMetrics extends HashMap<String, Metric> implements MetricSet {

    public static MetricSet metricsFor(ServiceCache cache) {
        GuavaCacheMetrics metrics = new GuavaCacheMetrics();
        metrics.put(name(cache.getCacheName(), "hitRate"), (Gauge<Double>) () -> cache.getCache().stats().hitRate());
        metrics.put(name(cache.getCacheName(), "hitCount"), (Gauge<Long>) () -> cache.getCache().stats().hitCount());
        metrics.put(name(cache.getCacheName(), "missCount"), (Gauge<Long>) () -> cache.getCache().stats().missCount());
        metrics.put(name(cache.getCacheName(), "loadExceptionCount"), (Gauge<Long>) () -> cache.getCache().stats().loadExceptionCount());
        metrics.put(name(cache.getCacheName(), "evictionCount"), (Gauge<Long>) () -> cache.getCache().stats().evictionCount());
        return metrics;
    }

    @Override
    public Map<String, Metric> getMetrics() {
        return this;
    }
}
