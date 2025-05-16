package com.inttra.mercury.cloudsdk.paramstore.api;

import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;

import java.util.List;

public interface ParameterStore {
    /* Basic parameter operations */
    Parameter getParameter(String name);
    Parameter getParameter(String name, boolean decryption);
    void putParameter(String name, String value, ParameterType type);
    void putParameter(String name, String value, ParameterType type, boolean overwrite);
    
    // other methods 
    //void deleteParameter(String name);
    //boolean hasParameter(String name);
    
    // Multiple parameter operations
    //List<Parameter> getParameters(List<String> names);
    //List<Parameter> getParameters(List<String> names, boolean decryption);
    List<Parameter> getParametersByPath(String path);
    List<Parameter> getParametersByPath(String path, boolean recursive, boolean decryption);
    
    // Parameter labeling
    //void labelParameter(String name, List<String> labels);
    //List<Parameter> getParametersByLabel(String label);
}

