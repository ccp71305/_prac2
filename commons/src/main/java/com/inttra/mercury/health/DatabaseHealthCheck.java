package com.inttra.mercury.health;

import com.codahale.metrics.health.HealthCheck;
import com.google.inject.Inject;
import com.inttra.mercury.database.mapper.aurora.DatabaseHealthCheckMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * Health Check Implementation to keep tab of the services
 */
@Slf4j
public class DatabaseHealthCheck extends HealthCheck {

    @Inject
    private DatabaseHealthCheckMapper mapper;

    @Override
    public Result check() throws Exception {
        try {
            if (mapper.ping() == 1) {
                return Result.healthy();
            } else {
                return Result.unhealthy("Error connecting to Database");
            }
        } catch (Exception e) {
            log.error("Database Connectivity Error", e);
            return Result.unhealthy("Error connecting to Database");
        }
    }
} 