package com.inttra.mercury.dynamo.respository;

import lombok.Builder;
import lombok.Value;

/**
 * By default Scan API should be disabled and enable explicitly in DAO. This helps easy identify which
 * DAO using Scan API which is a very expensive call.
 */
@Builder
@Value
public class DynamoRepositoryConfig {

    private Class domainType;

    private boolean isFindAllUnpaginatedScanEnabled;

    private boolean isFindAllUnpaginatedScanCountEnabled;

    private boolean isDeleteAllUnpaginatedScanEnabled;

    private boolean isCountUnpaginatedScanEnabled;

}
