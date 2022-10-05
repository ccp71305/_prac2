package com.inttra.mercury.health;

import com.codahale.metrics.health.HealthCheck;

/**
 * Health Check Implementation to keep tab of the services
 */
public class AppHealthCheck extends HealthCheck {

    @Override
    protected Result check() throws Exception {
        return Result.healthy();
    }
} 