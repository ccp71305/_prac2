package com.inttra.mercury.cloudsdk.paramstore.api;

import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;

import java.time.Instant;


public interface CloudParameter {
    String getName();
    String getValue();
    ParameterType getType();
    Instant getLastModifiedDate();
    String getVersion();
    String getArn();
}