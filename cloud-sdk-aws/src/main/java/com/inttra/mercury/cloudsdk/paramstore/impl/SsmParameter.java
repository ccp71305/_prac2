package com.inttra.mercury.cloudsdk.paramstore.impl;

import java.time.Instant;
import com.inttra.mercury.cloudsdk.paramstore.api.Parameter;
import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;

public class SsmParameter implements Parameter {
    private final software.amazon.awssdk.services.ssm.model.Parameter ssmParameter;
    public SsmParameter(software.amazon.awssdk.services.ssm.model.Parameter ssmParameter) {
        this.ssmParameter = ssmParameter;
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
        return mapParameterType(ssmParameter.type().name());
    }
    @Override
    public Instant getLastModifiedDate() {
        return ssmParameter.lastModifiedDate();
    }
    @Override
    public String getVersion() {
        return String.valueOf(ssmParameter.version());
    }
    @Override
    public String getArn() {
        return ssmParameter.arn();
    }
    private ParameterType mapParameterType(String awsType) {
        // Map AWS parameter types to abstraction types
        return ParameterType.valueOf(awsType);
    }
}
