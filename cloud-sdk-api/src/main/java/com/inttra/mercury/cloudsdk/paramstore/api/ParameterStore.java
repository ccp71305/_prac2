package com.inttra.mercury.cloudsdk.paramstore.api;

import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ParameterStore {
    /* Basic parameter operations */
    Optional<CloudParameter> getParameter(String name);
    Optional<CloudParameter> getParameter(String name, boolean decryption);
    void putParameter(String name, String value, ParameterType type);
    void putParameter(String name, String value, ParameterType type, boolean overwrite);
    
    /**
     * Replaces parameter placeholders in a configuration map with their actual values.
     * Placeholders should be in the format ${awsps:parameter-name}
     *
     * @param config The configuration map containing placeholders to be replaced
     */
    void replacePlaceholders(Map<String, Object> config);
    
    // other methods 
    
    // Multiple parameter operations
    List<CloudParameter> getParametersByPath(String path);
    List<CloudParameter> getParametersByPath(String path, boolean recursive, boolean decryption);
    
}

