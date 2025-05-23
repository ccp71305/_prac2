package com.inttra.mercury.cloudsdk.paramstore.impl;

import java.time.Instant;
import java.util.Objects;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.ssm.model.Parameter;

/**
 * Wraps an AWS SSM CloudParameter from the AWS SDK v2.
 */
@Slf4j
public class SsmParameter implements CloudParameter {
    private final Parameter ssmParameter;
    
    public SsmParameter(Parameter ssmParameter) {
        this.ssmParameter = Objects.requireNonNull(ssmParameter, "ssmParameter must not be null");
    }
    
    @Override
    public String getName() {
        return ssmParameter.name();
    }
    
    @Override
    public String getValue() {
        return ssmParameter.value();
    }
    
    @Override
    public ParameterType getType() {
        String awsType = ssmParameter.typeAsString();
        try {
            return ParameterType.valueOf(awsType);
        } catch (IllegalArgumentException | NullPointerException e) {            
            log.warn("Unknown parameter type: {}", awsType, e);
            return ParameterType.UNKNOWN; 
        }
    }
    
    @Override
    public Instant getLastModifiedDate() {
        return ssmParameter.lastModifiedDate();
    }
    
    @Override
    public String getVersion() {
        return ssmParameter.version() != null ? String.valueOf(ssmParameter.version()) : null;
    }
    
    @Override
    public String getArn() {
        return ssmParameter.arn();
    }
}