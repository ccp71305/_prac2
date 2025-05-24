package com.inttra.mercury.cloudsdk.paramstore.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;
import com.inttra.mercury.cloudsdk.paramstore.transform.ParameterTransformation;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import com.inttra.mercury.cloudsdk.paramstore.exception.ParameterStoreException;

import lombok.extern.slf4j.Slf4j;

import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;
import software.amazon.awssdk.services.ssm.model.ParameterNotFoundException;
import software.amazon.awssdk.services.ssm.model.PutParameterRequest;
import software.amazon.awssdk.services.ssm.model.SsmException;
import software.amazon.awssdk.services.ssm.model.DescribeParametersRequest;
import software.amazon.awssdk.services.ssm.model.DescribeParametersResponse;
import software.amazon.awssdk.services.ssm.model.ParameterMetadata;
import software.amazon.awssdk.services.ssm.model.ParameterStringFilter;

import java.util.List;
import java.util.ArrayList;
import java.util.ListIterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.Optional;

/**
 * Implementation of CloudParameterStore interface for AWS Systems Manager Parameter Store.
 * Provides functionality to interact with AWS SSM parameters, including getting, putting,
 * and describing parameters, as well as handling parameter transformations and placeholder replacements.
 */
@Slf4j
public class SsmCloudParameterStore implements CloudParameterStore {
    
    /** AWS SSM client for interacting with Parameter Store */
    private final SsmClient ssmClient;
    
    /** List of transformations to apply to parameter values */
    private final List<ParameterTransformation> transformations;
    
    /**
     * Constructs a new SsmCloudParameterStore instance.
     *
     * @param ssmClient The AWS SSM client to use for parameter operations
     * @param transformations List of parameter transformations to apply. If null, defaults to SsmParameterTransformation
     */
    public SsmCloudParameterStore(SsmClient ssmClient, List<ParameterTransformation> transformations) {
        this.ssmClient = ssmClient;
        this.transformations = transformations != null ? new ArrayList<>(transformations)
            : new ArrayList<>(List.of(new SsmParameterTransformation()));
    }
    
    /**
     * Retrieves a parameter by name without decryption.
     *
     * @param name The name of the parameter to retrieve
     * @return Optional containing the parameter if found, empty otherwise
     */
    @Override
    public Optional<CloudParameter> getParameter(String name) {
        
        return getParameter(name, false);
    }
    
    /**
     * Retrieves a parameter by name with optional decryption.
     *
     * @param name The name of the parameter to retrieve
     * @param decryption Whether to decrypt the parameter value
     * @return Optional containing the parameter if found, empty otherwise
     * @throws ParameterStoreException if the parameter retrieval fails
     */
    @Override
    public Optional<CloudParameter> getParameter(String name, boolean decryption) {
        
        log.info("Getting parameter: {}, decryption: {}", name, decryption);
        GetParameterRequest request = GetParameterRequest.builder()
            .name(name)
            .withDecryption(decryption)
            .build();
        
        try {
            GetParameterResponse response = ssmClient.getParameter(request);
            
            if (response == null || response.parameter() == null) {
                log.warn("No parameter found for name: {}", name);
                return Optional.empty();
            }
            return Optional.of(new SsmParameter(response.parameter()));
        } catch (ParameterNotFoundException e) {
            log.warn("Parameter not found: {}", name);
            return Optional.empty();
        } catch (SsmException e) {
            log.error("Failed to get parameter: {}", name, e);
            throw new ParameterStoreException("Failed to get parameter: " + name, e);
        }
    }
    
    /**
     * Stores a new parameter or updates an existing one without overwriting.
     *
     * @param name The name of the parameter
     * @param value The value to store
     * @param type The type of the parameter
     * @throws ParameterStoreException if the parameter storage fails or the type is unknown
     */
    @Override
    public void putParameter(String name, String value, CloudParameterType type) {
        putParameter(name, value, type, false);
    }
    
    /**
     * Stores a new parameter or updates an existing one with overwrite option.
     *
     * @param name The name of the parameter
     * @param value The value to store
     * @param type The type of the parameter
     * @param overwrite Whether to overwrite an existing parameter
     * @throws ParameterStoreException if the parameter storage fails or the type is unknown
     */
    @Override
    public void putParameter(String name, String value, CloudParameterType type, boolean overwrite) {
        try {
            String awsType = mapToAwsParameterType(type);
            if (awsType == null) {
                log.error("Unknown parameter type: {}", type);
                throw new ParameterStoreException("Unknown parameter type: " + type + " for parameter: " + name, null);
            }
            log.info("Putting parameter: {}, type: {}, overwrite: {}", name, awsType, overwrite);
            PutParameterRequest request = PutParameterRequest.builder()
                .name(name)
                .value(value)
                .type(mapToAwsParameterType(type))
                .overwrite(overwrite)
                .build();
            
            ssmClient.putParameter(request);
        } catch (SsmException e) {
            log.error("Failed to put parameter: {}", name, e);
            throw new ParameterStoreException("Failed to put parameter: " + name, e);
        }
    }
    
    /**
     * Describes all parameters in the Parameter Store.
     *
     * @return A list of parameter names
     */
    @Override
    public List<String> describeParameters() {
        return describeParameters(null);
    }
    
    /**
     * Describes parameters in the Parameter Store with a specific path prefix.
     *
     * @param pathPrefix The path prefix to filter parameters
     * @return A list of parameter names matching the path prefix
     * @throws ParameterStoreException if the parameter description fails
     */
    @Override
    public List<String> describeParameters(String pathPrefix) {
        try {
            List<String> parameterNames = new ArrayList<>();
            String nextToken = null;
            
            do {
                DescribeParametersRequest.Builder requestBuilder = DescribeParametersRequest.builder();
                if (pathPrefix != null) {
                    requestBuilder.parameterFilters(
                        ParameterStringFilter.builder()
                            .key("Name")
                            .option("BeginsWith")
                            .values(pathPrefix)
                            .build()
                    );
                }
                if (nextToken != null) {
                    requestBuilder.nextToken(nextToken);
                }
                
                DescribeParametersResponse response = ssmClient.describeParameters(requestBuilder.build());
                if (response != null && response.parameters() != null) {
                    response.parameters().stream()
                        .map(ParameterMetadata::name)
                        .forEach(parameterNames::add);
                    nextToken = response.nextToken();
                } else {
                    nextToken = null;
                }
            } while (nextToken != null);
            
            return parameterNames;
        } catch (SsmException e) {
            log.error("Failed to describe parameters", e);
            throw new ParameterStoreException("Failed to describe parameters", e);
        }
    }
    
    private static final Map<String, CloudParameterType> AWS_TO_TYPE = Map.of(
        "String", CloudParameterType.STRING,
        "SecureString", CloudParameterType.SECURE_STRING,
        "StringList", CloudParameterType.STRING_LIST
    );
    
    private CloudParameterType mapFromAwsParameterType(String awsType) {
        return AWS_TO_TYPE.getOrDefault(awsType, CloudParameterType.UNKNOWN);
    }
    
    private static final Map<CloudParameterType, String> TYPE_TO_AWS = Map.of(
        CloudParameterType.STRING, "String",
        CloudParameterType.SECURE_STRING, "SecureString",
        CloudParameterType.STRING_LIST, "StringList"
    );
    
    private String mapToAwsParameterType(CloudParameterType type) {
        // Return null if unknown, caller should handle
        return TYPE_TO_AWS.getOrDefault(type, null);
    }
    
    /**
     * Replaces placeholders in the provided configuration object.
     *
     * @param config The configuration object containing placeholders to replace
     */
    @Override
    public void replacePlaceholders(Map<String, Object> config) {
        if (config == null) {
            log.warn("Config is null, nothing to replace");
            return;
        }
        replacePlaceholdersInObject(config);
    }
    
    /**
     * Recursively replaces placeholders in the given object.
     *
     * @param obj The object to process for placeholder replacement
     * @param <T> The type of the object
     */
    @SuppressWarnings("unchecked")
    private <T> void replacePlaceholdersInObject(T obj) {
        if (obj instanceof Map map) {
            handleMap((Map<String, Object>) map);
        } else if (obj instanceof List list) {
            handleList((List<Object>) list);
        }
    }
    
    /**
     * Handles placeholder replacement in a list.
     *
     * @param list The list to process
     */
    private void handleList(List<Object> list) {
        for (ListIterator<Object> iterator = list.listIterator(); iterator.hasNext(); ) {
            Object item = iterator.next();
            
            // Handle-nested structures recursively
            if (item instanceof Map || item instanceof List) {
                replacePlaceholdersInObject(item);
                continue;
            }
            
            // Handle string values
            if (item instanceof String stringValue) {
                String transformedValue = applyTransformations(stringValue);
                if (!stringValue.equals(transformedValue)) {
                    iterator.set(transformedValue);
                }
            }
        }
    }
    
    /**
     * Handles placeholder replacement in a map.
     *
     * @param map The map to process
     */
    private void handleMap(Map<String, Object> map) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            
            // Handle-nested structures recursively
            if (value instanceof Map || value instanceof List) {
                replacePlaceholdersInObject(value);
                continue;
            }
            
            // Handle string values
            if (value instanceof String stringValue) {
                String transformedValue = applyTransformations(stringValue);
                if (!stringValue.equals(transformedValue)) {
                    entry.setValue(transformedValue);
                }
            }
        }
    }
    
    /**
     * Applies transformations to a string value.
     *
     * @param value The string value to transform
     * @return The transformed string value
     */
    private String applyTransformations(String value) {
        String result = value;
        for (ParameterTransformation transformation : transformations) {
            Matcher matcher = transformation.getPattern().matcher(result);
            StringBuilder sb = new StringBuilder();
            while (matcher.find()) {
                String placeholder = matcher.group(1);
                Optional<String> replacement = transformation.transform(placeholder, this);
                if (replacement.isPresent()) {
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement.get()));
                } else {
                    log.warn("Unsupported placeholder detected: [Placeholder: '{}', Context: '{}', Transformation: '{}']",
                        placeholder, value, transformation.getClass().getSimpleName());
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group())); // Use quoteReplacement to escape the original placeholder
                }
            }
            matcher.appendTail(sb);
            result = sb.toString();
        }
        return result;
    }    
}
