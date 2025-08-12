package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;

public class TestRepositoryConfig {
    public static DynamoRepositoryConfig create(Class<?> domainType) {
        return DynamoRepositoryConfig.builder()
            .domainType(domainType)
            .isFindAllUnpaginatedScanEnabled(true)
            .isFindAllUnpaginatedScanCountEnabled(false)
            .isDeleteAllUnpaginatedScanEnabled(false)
            .isCountUnpaginatedScanEnabled(false)
            .build();
    }
}
