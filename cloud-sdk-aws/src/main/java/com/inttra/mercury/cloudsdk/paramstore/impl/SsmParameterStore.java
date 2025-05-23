package com.inttra.mercury.cloudsdk.paramstore.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;
import com.inttra.mercury.cloudsdk.paramstore.transform.ParameterTransformation;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import com.inttra.mercury.cloudsdk.storage.exception.ParameterStoreException;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathRequest;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathResponse;
import software.amazon.awssdk.services.ssm.model.PutParameterRequest;
import software.amazon.awssdk.services.ssm.model.SsmException;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Optional;

@Slf4j
public class SsmParameterStore implements ParameterStore {    
    
    private final SsmClient ssmClient;
    
    private final List<ParameterTransformation> transformations;
    
    public SsmParameterStore(SsmClient ssmClient, List<ParameterTransformation> transformations) {
        this.ssmClient = ssmClient;
        this.transformations = transformations != null ? new ArrayList<>(transformations)
            : new ArrayList<>(List.of(new SsmParameterTransformation()));
    }
    
    @Override
    public Optional<CloudParameter> getParameter(String name) {
        
        return getParameter(name, false);
    }
    
    @Override
    public Optional<CloudParameter> getParameter(String name, boolean decryption) {
        try {
            log.info("Getting parameter: {}, decryption: {}", name, decryption);
            GetParameterRequest request = GetParameterRequest.builder()
                .name(name)
                .withDecryption(decryption)
                .build();
            
            GetParameterResponse response = ssmClient.getParameter(request);
            
            if (response == null || response.parameter() == null) {
                log.warn("No parameter found for name: {}", name);
                return Optional.empty();
            }
            return Optional.of(new SsmParameter(response.parameter()));
        } catch (SsmException e) {
            log.error("Failed to get parameter: {}", name, e);
            throw new ParameterStoreException("Failed to get parameter: " + name, e);
        }
    }
    
    @Override
    public void putParameter(String name, String value, ParameterType type) {
        putParameter(name, value, type, false);
    }
    
    @Override
    public void putParameter(String name, String value, ParameterType type, boolean overwrite) {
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
            throw new ParameterStoreException("Failed to put parameter: " + name, e);
        }
    }
    
    @Override
    public List<CloudParameter> getParametersByPath(String path) {
        return getParametersByPath(path, false, false);
    }
    
    @Override
    public List<CloudParameter> getParametersByPath(String path, boolean recursive, boolean decryption) {
        
        try {
            List<CloudParameter> cloudParameters = new ArrayList<>();
            String nextToken = null;
            
            do {
                log.info("Getting parameters by path: {}, recursive: {}, decryption: {}, nextToken: {}", path, recursive, decryption, nextToken);
                GetParametersByPathRequest.Builder requestBuilder = GetParametersByPathRequest.builder()
                    .path(path)
                    .recursive(recursive)
                    .withDecryption(decryption)
                    .nextToken(nextToken);
                
                GetParametersByPathResponse response = ssmClient.getParametersByPath(requestBuilder.build());
                if (response != null && response.parameters() != null) {
                    response.parameters().forEach(parameter -> cloudParameters.add(new SsmParameter(parameter)));
                    nextToken = response.nextToken();
                } else {
                    nextToken = null;
                }
            } while (nextToken != null);
            
            if (cloudParameters.isEmpty()) {
                log.warn("No parameters found for path: {}", path);
            }
            
            return cloudParameters;
        } catch (SsmException e) {
            log.error("Failed to get parameters by path: {}", path, e);
            throw new ParameterStoreException("Failed to get parameters by path: " + path, e);
        }
    }
    
    private static final Map<String, ParameterType> AWS_TO_TYPE = Map.of(
        "String", ParameterType.STRING,
        "SecureString", ParameterType.SECURE_STRING,
        "StringList", ParameterType.STRING_LIST
    );
    
    private ParameterType mapFromAwsParameterType(String awsType) {
        return AWS_TO_TYPE.getOrDefault(awsType, ParameterType.UNKNOWN);
    }
    
    private static final Map<ParameterType, String> TYPE_TO_AWS = Map.of(
        ParameterType.STRING, "String",
        ParameterType.SECURE_STRING, "SecureString",
        ParameterType.STRING_LIST, "StringList"
    );
    
    private String mapToAwsParameterType(ParameterType type) {
        // Return null if unknown, caller should handle
        return TYPE_TO_AWS.getOrDefault(type, null);
    }
    
    @SuppressWarnings("unchecked")
    @Override
    public void replacePlaceholders(Map<String, Object> config) {
        if (config == null) {
            log.warn("Config is null, nothing to replace");
            return;
        }
        replacePlaceholdersInObject(config);
    }
    
    // Recursively handle maps and lists for placeholder replacement
    private void replacePlaceholdersInObject(Object obj) {
        if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                Object value = entry.getValue();
                if (value instanceof Map || value instanceof List) {
                    replacePlaceholdersInObject(value);
                } else if (value instanceof String) {
                    String strValue = (String) value;
                    String replaced = applyTransformations(strValue);
                    if (!strValue.equals(replaced)) {
                        entry.setValue(replaced);
                    }
                }
            }
        } else if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            for (int i = 0; i < list.size(); i++) {
                Object value = list.get(i);
                if (value instanceof Map || value instanceof List) {
                    replacePlaceholdersInObject(value);
                } else if (value instanceof String) {
                    String strValue = (String) value;
                    String replaced = applyTransformations(strValue);
                    if (!strValue.equals(replaced)) {
                        list.set(i, replaced);
                    }
                }
            }
        }
    }
    
    private String applyTransformations(String value) {
        String result = value;
        for (ParameterTransformation transformation : transformations) {
            Matcher matcher = transformation.getPattern().matcher(result);
            StringBuffer sb = new StringBuffer();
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
