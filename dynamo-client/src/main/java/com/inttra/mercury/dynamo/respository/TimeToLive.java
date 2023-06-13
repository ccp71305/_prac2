package com.inttra.mercury.dynamo.respository;

import java.util.Date;

/**
 * Exposes a property that can be used by DynamoDB to enforce a TTL policy.
 */

public interface TimeToLive {

    public static final String EXPIRES_ON_ATTRIBUTE_NAME = "expiresOn";

    public Date getExpiresOn();
}
