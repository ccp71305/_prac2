package com.inttra.mercury.cloudsdk.paramstore.transform.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.ParameterTransformation;

import java.util.regex.Matcher;
import java.util.Optional;
import java.util.regex.Pattern;

public class SsmParameterTransformation implements ParameterTransformation {
    private static final Pattern SSM_PATTERN = Pattern.compile("\\$\\{awsps:([a-zA-Z0-9\\-]+)\\}");
    
    @Override
    public Pattern getPattern() {
        return SSM_PATTERN;
    }
    
    @Override
    public Optional<String> transform(String placeholder, ParameterStore parameterStore) {
        
        return parameterStore.getParameter(placeholder, true) 
            .map(CloudParameter::getValue);
    }
}
