package com.inttra.mercury.cloudsdk.paramstore.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.Parameter;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;
import software.amazon.awssdk.services.ssm.model.PutParameterRequest;

import java.util.Collections;
import java.util.List;

public class SsmParameterStore implements ParameterStore {
    private final SsmClient ssmClient;
    
    public SsmParameterStore(SsmClient ssmClient) {
        this.ssmClient = ssmClient;
    }
    
    @Override
    public Parameter getParameter(String name) {
        return getParameter(name, false);
    }
    
    @Override
    public Parameter getParameter(String name, boolean decryption) {
        GetParameterRequest request = GetParameterRequest.builder()
            .name(name)
            .withDecryption(decryption)
            .build();
        
        GetParameterResponse response = ssmClient.getParameter(request);
        return new SsmParameter(response.parameter());
    }
    
    @Override
    public void putParameter(String name, String value, ParameterType type) {
        putParameter(name, value, type, false);
    }
    
    @Override
    public void putParameter(String name, String value, ParameterType type, boolean overwrite) {
        PutParameterRequest request = PutParameterRequest.builder()
            .name(name)
            .value(value)
            .type(mapToAwsParameterType(type))
            .overwrite(overwrite)
            .build();
        
        ssmClient.putParameter(request);
    }
    
    @Override
    public List<Parameter> getParametersByPath(String path) {
        return getParametersByPath(path, false, false);
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public List<Parameter> getParametersByPath(String path, boolean recursive, boolean decryption) {
        
        return Collections.EMPTY_LIST;
    }
    
    // Other method implementations...
    
    private ParameterType mapFromAwsParameterType(String awsType) {
        // Map AWS parameter types to abstraction types
        return null; // TODO NO OP
    }
    
    private String mapToAwsParameterType(ParameterType type) {
        // Map abstraction types to AWS parameter types
        // TODO NO OP 
        return null;
    }
}
