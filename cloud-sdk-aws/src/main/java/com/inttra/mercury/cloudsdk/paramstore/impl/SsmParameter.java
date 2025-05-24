package com.inttra.mercury.cloudsdk.paramstore.impl;

import java.time.Instant;
import java.util.Objects;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.ssm.model.Parameter;

/**
 * Implementation of CloudParameter that wraps an AWS Systems Manager Parameter Store parameter.
 * This class provides access to parameter metadata and values from AWS SSM service.
 */
@Slf4j
public class SsmParameter implements CloudParameter {
    private final Parameter ssmParameter;
    
    /**
     * Constructs a new SsmParameter instance.
     * @param ssmParameter The AWS SSM Parameter to wrap. Must not be null.
     * @throws NullPointerException if the provided ssmParameter is null.
     */
    public SsmParameter(Parameter ssmParameter) {
        this.ssmParameter = Objects.requireNonNull(ssmParameter, "ssmParameter must not be null");
    }
    
    /**
     * Retrieves the name of the parameter.
     * @return The name of the parameter as a String.
     */
    @Override
    public String getName() {
        return ssmParameter.name();
    }
    
    /**
     * Retrieves the value of the parameter.
     * @return The value of the parameter as a String.
     */
    @Override
    public String getValue() {
        return ssmParameter.value();
    }
    
    /**
     * Retrieves the type of the parameter.
     * Converts the AWS SSM parameter type to the internal CloudParameterType enum.
     * If the type cannot be mapped, returns CloudParameterType.UNKNOWN.
     * @return The type of the parameter as a CloudParameterType enum.
     */
    @Override
    public CloudParameterType getType() {
        String awsType = ssmParameter.typeAsString();
        try {
            return CloudParameterType.valueOf(awsType);
        } catch (IllegalArgumentException | NullPointerException e) {            
            log.warn("Unknown parameter type: {}", awsType, e);
            return CloudParameterType.UNKNOWN; 
        }
    }
    
    /**
     * Retrieves the timestamp of the last modification to the parameter.
     * @return The last modified date as an Instant.
     */
    @Override
    public Instant getLastModifiedDate() {
        return ssmParameter.lastModifiedDate();
    }
    
    /**
     * Retrieves the version of the parameter.
     * @return The version of the parameter as a String, or null if the version is not available.
     */
    @Override
    public String getVersion() {
        return ssmParameter.version() != null ? String.valueOf(ssmParameter.version()) : null;
    }
    
    /**
     * Retrieves the Amazon Resource Name (ARN) of the parameter.
     * @return The ARN of the parameter as a String.
     */
    @Override
    public String getArn() {
        return ssmParameter.arn();
    }
}