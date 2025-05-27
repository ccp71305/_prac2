package com.inttra.mercury.cloudsdk.paramstore.main;

//For experimenting and testing only. Do not push to production

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.factory.ParameterStoreClientFactory;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Slf4j
public class Main {
    private static CloudParameterStore cloudParameterStore;
    
    public static void main(String[] args) {
        //configWithCustomTimeout();
        
        //config = configWithEnvVariables();
        
        AwsParameterStoreConfig config = configWithDefaultTimeout();
        
        // Create Parameter Store using factory
        cloudParameterStore = ParameterStoreClientFactory.createParameterStore(config);
        // The store is now configured and ready to use
        log.info("Parameter Store created successfully");
        
        try {
            
            printCurrentCredentialsSource();           
            getOneParameter();
            //putParameter();
            //describeAllParameters(); 
            //getParameterByPath();
            
        } catch (Exception e) {
            log.error("Error using Parameter Store: " + e.getMessage());
        }
    }
    
    private static AwsParameterStoreConfig configWithDefaultTimeout() {
        
        // Use ProfileCredentialsProvider to use the same credentials as IntelliJ AWS Toolkit
        ProfileCredentialsProvider credentialsProvider = ProfileCredentialsProvider.builder()
            .profileName("default") 
            .build();        
        
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(new AwsRegionWrapper(Region.US_EAST_1))
            .credentialsProvider(new AwsCredentialsProviderWrapper(credentialsProvider))
            .build();
        
        log.info("Client Execution Timeout: " + config.getClientExecutionTimeout());
        return config;
    }
    
    private static void printCurrentCredentialsSource() {
        try {
            ProfileCredentialsProvider provider = ProfileCredentialsProvider.builder()
                .profileName("default")
                .build();
            AwsCredentials credentials = provider.resolveCredentials();
            log.info("//////////////////////////////////////////////////////////////");
            log.info("Credential Type: " + credentials.getClass().getSimpleName());
            log.info("Access Key ID: " + credentials.accessKeyId().substring(0, 20) + "..."); 
            log.info("Using Profile: default");
            log.info("//////////////////////////////////////////////////////////////");
        } catch (Exception e) {
            log.error("Error resolving credentials: " + e.getMessage());
            e.printStackTrace();
        }
        
    }
    
    private static void getOneParameter() {
        try {
            // Example: List parameters by path
            Optional<CloudParameter> parameter = cloudParameterStore.getParameter("/inttra/int/appianway/networkservices/authclientid");
            parameter.ifPresentOrElse(
                param -> log.info("Parameter Name: " + param.getName() + ", Value: " + param.getValue()),
                () -> log.info("Parameter not found")
            );
        } catch (Exception e) {
            log.error("Error using Parameter Store: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void describeAllParameters(){
        try {
            // List all parameters
            log.info("\nListing all parameters:"); // 228 system parameters in INT env
            log.info("=======================");
            List<String> allParams = cloudParameterStore.describeParameters();
            allParams.forEach(System.out::println);
            
            // List parameters with a specific prefix
            String prefix = "/inttra/int";
            log.info("\nListing parameters with prefix: " + prefix);
            log.info("=====================================");
            List<String> prefixParams = cloudParameterStore.describeParameters(prefix);
            prefixParams.forEach(System.out::println);
            
            // Get specific parameter value (example)
            String paramName = "/inttra/int/appianway/networkservices/authclientid";
            log.info("\nGetting specific parameter: " + paramName);
            log.info("=====================================");
            Optional<CloudParameter> parameter = cloudParameterStore.getParameter(paramName);
            parameter.ifPresentOrElse(
                param -> log.info("Value: " + param.getValue()),
                () -> log.info("Parameter not found")
            );
            
        } catch (Exception e) {
            log.error("Error using Parameter Store: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static AwsParameterStoreConfig configWithEnvVariables() {
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(new AwsRegionWrapper(Region.of(System.getenv("AWS_REGION"))))
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(
                        System.getenv("AWS_ACCESS_KEY_ID"),
                        System.getenv("AWS_SECRET_ACCESS_KEY")
                    )
                )
            ))
            .build();
        return config;
    }
    
    private static void putParameter() {
        try {
            String parameterName = "/inttra/int/test/example-parameter";
            String parameterValue = "test-value-" + System.currentTimeMillis();
            
            log.debug("");
            // Check if parameter exists first
            Optional<CloudParameter> existingParameter = cloudParameterStore.getParameter(parameterName);
            if (existingParameter.isPresent()) {
                // Parameter exists, update with overwrite=true
                log.info("Updating existing parameter: " + parameterName);
                cloudParameterStore.putParameter(parameterName, parameterValue, CloudParameterType.STRING, true);
            } else {
                // Parameter doesn't exist, create new
                log.info("Creating new parameter: {}", parameterName);
                cloudParameterStore.putParameter(parameterName, parameterValue, CloudParameterType.STRING);
            }
            
            
            // Verify the final state
            Optional<CloudParameter> finalParameter = cloudParameterStore.getParameter(parameterName);
            if (finalParameter.isPresent()) {
                log.info("Parameter final state - Name: {}, Value: {}, Version: {}", finalParameter.get().getName(), 
                    finalParameter.get().getValue(),
                    finalParameter.get().getVersion());
            } else {
                log.info("Parameter not found after operation");
            }            
            
        } catch (Exception e) {
            log.error("Error using Parameter Store: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void configWithCustomTimeout() {
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(new AwsRegionWrapper(Region.US_WEST_2))
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                DefaultCredentialsProvider.create()
            ))
            .clientExecutionTimeout(Duration.ofSeconds(30))
            .build();
        
        log.info("Client Execution Timeout: {}", config.getClientExecutionTimeout());
    }
}
