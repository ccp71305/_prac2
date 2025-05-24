package com.inttra.mercury.cloudsdk.paramstore.transform.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.ParameterTransformation;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Implementation of {@link ParameterTransformation} for AWS Systems Manager (SSM) parameters.
 * This class provides functionality to identify and transform placeholders in the format
 * `${awsps:<parameter-name>}` by retrieving their values from the {@link CloudParameterStore}.
 * Typically, this class is used to transform placeholders in configuration files, specially 
 * in application.conf files.
 */
public class SsmParameterTransformation implements ParameterTransformation {
    
    /**
     * Regular expression pattern to match placeholders in the format `${awsps:<parameter-name>}`.
     */
    private static final Pattern SSM_PATTERN = Pattern.compile("\\$\\{awsps:([a-zA-Z0-9\\-]+)\\}");
    
    /**
     * Returns the regular expression pattern used to identify placeholders.
     *
     * @return A {@link Pattern} object representing the placeholder format.
     */
    @Override
    public Pattern getPattern() {
        return SSM_PATTERN;
    }
    
    /**
     * Transforms a placeholder by retrieving its value from the provided {@link CloudParameterStore}.
     *
     * @param placeholder The placeholder string to transform (e.g., the parameter name).
     * @param cloudParameterStore The {@link CloudParameterStore} used to retrieve the parameter value.
     * @return An {@link Optional} containing the transformed value if found, or an empty {@link Optional} if not.
     */
    @Override
    public Optional<String> transform(String placeholder, CloudParameterStore cloudParameterStore) {
        
        return cloudParameterStore.getParameter(placeholder, true) 
            .map(CloudParameter::getValue);
    }
}
