package com.inttra.mercury.cloudsdk.paramstore.api;

import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;

import java.util.List;
import java.util.Map;
import java.util.Optional;


/**
 * Interface for interacting with cloud parameter stores like AWS Systems Manager Parameter Store.
 * Provides operations for retrieving, storing, and managing parameters.
 */
public interface CloudParameterStore {
    
    /**
     * Retrieves a parameter by its name.
     *
     * @param name The name of the parameter to retrieve
     * @return An Optional containing the parameter if found, empty otherwise
     */
    Optional<CloudParameter> getParameter(String name);
    
    /**
     * Retrieves a parameter by its name with control over decryption.
     *
     * @param name The name of the parameter to retrieve
     * @param decryption Whether to decrypt SecureString parameters
     * @return An Optional containing the parameter if found, empty otherwise
     */
    Optional<CloudParameter> getParameter(String name, boolean decryption);
    
    /**
     * Creates a new parameter or updates an existing one if overwrite is enabled.
     *
     * @param name The name of the parameter to create
     * @param value The value to store in the parameter
     * @param type The type of parameter (String, StringList, or SecureString)
     */
    void putParameter(String name, String value, CloudParameterType type);
    
    /**
     * Creates a new parameter with explicit control over overwrite behavior.
     *
     * @param name The name of the parameter to create
     * @param value The value to store in the parameter
     * @param type The type of parameter (String, StringList, or SecureString)
     * @param overwrite Whether to overwrite the parameter if it already exists
     */
    void putParameter(String name, String value, CloudParameterType type, boolean overwrite);
    
    /**
     * Replaces parameter placeholders in a configuration map with their actual values.
     * This is typically to replace the placeholders in application.yml.
     * Placeholders should be in the format ${awsps:parameter-name}
     *
     * @param config The configuration map containing placeholders to be replaced
     */
    void replacePlaceholders(Map<String, Object> config);
    
    /**
     * Lists all parameter names available in the parameter store.
     *
     * @return A list of parameter names
     */   
    List<String> describeParameters();
    
    /**
     * Lists parameter names that begin with the specified path prefix.
     *
     * @param pathPrefix The path prefix to filter parameters by
     * @return A list of parameter names that match the path prefix
     */
    List<String> describeParameters(String pathPrefix);
    
    
}

