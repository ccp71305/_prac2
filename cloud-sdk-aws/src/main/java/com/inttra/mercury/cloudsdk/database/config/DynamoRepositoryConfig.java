package com.inttra.mercury.cloudsdk.database.config;

import lombok.Builder;
import lombok.Value;

/**
 * By default, Scan API should be disabled and enable explicitly in DAO. This helps easy identify which
 * DAO using Scan API which is a very expensive call.
 */
@Builder
@Value
public class DynamoRepositoryConfig {
    
    Class domainType;
    
    boolean isFindAllUnpaginatedScanEnabled;
    
    boolean isFindAllUnpaginatedScanCountEnabled;
    
    boolean isDeleteAllUnpaginatedScanEnabled;
    
    boolean isCountUnpaginatedScanEnabled;
    
}
