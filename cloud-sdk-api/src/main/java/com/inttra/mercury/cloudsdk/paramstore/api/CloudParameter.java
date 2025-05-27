package com.inttra.mercury.cloudsdk.paramstore.api;

import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;

import java.time.Instant;

/**
 * Interface representing a cloud parameter stored in a parameter store service.
 * Provides access to essential parameter attributes such as name, value, type,
 * and metadata.
 */
public interface CloudParameter {
    /**
     * Gets the name/key of the parameter.
     * @return the parameter name
     */
    String getName();
    
    /**
     * Gets the value of the parameter.
     * @return the parameter value
     */
    String getValue();
    
    /**
     * Gets the type of the parameter (e.g., String, SecureString).
     * @return the parameter type
     */
    CloudParameterType getType();
    
    /**
     * Gets the timestamp when the parameter was last modified.
     * @return the last modification timestamp
     */
    Instant getLastModifiedDate();
    
    /**
     * Gets the version number of the parameter.
     * @return the parameter version
     */
    String getVersion();
    
    /**
     * Gets the Amazon Resource Name (ARN) of the parameter.
     * @return the parameter ARN
     */
    String getArn();
}