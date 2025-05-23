package com.inttra.mercury.cloudsdk.paramstore.impl;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.ParameterTransformation;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import com.inttra.mercury.cloudsdk.storage.exception.ParameterStoreException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.*;

import org.yaml.snakeyaml.Yaml;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class SsmParameterStoreTest {
    
    private SsmClient ssmClient;
    private SsmParameterStore ssmParameterStore;
    
    @BeforeEach
    void setUp() {
        ssmClient = mock(SsmClient.class);
        ssmParameterStore = new SsmParameterStore(ssmClient,
            List.of(new SsmParameterTransformation()));
    }
    
    @Test
    void getParameter_withDecryption() {
        String paramName = "testParam";
        boolean decryption = true;
        
        Parameter ssmParameter = Parameter.builder()
            .name(paramName)
            .value("testValue")
            .type(ParameterType.STRING.name())
            .build();
        
        GetParameterResponse response = GetParameterResponse.builder()
            .parameter(ssmParameter)
            .build();
        
        when(ssmClient.getParameter(any(GetParameterRequest.class))).thenReturn(response);
        
        CloudParameter cloudParameter = ssmParameterStore.getParameter(paramName, decryption).orElse(null);
        
        ArgumentCaptor<GetParameterRequest> requestCaptor = ArgumentCaptor.forClass(GetParameterRequest.class);
        verify(ssmClient).getParameter(requestCaptor.capture());
        
        GetParameterRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.name()).isEqualTo(paramName);
        assertThat(capturedRequest.withDecryption()).isEqualTo(decryption);
        assertThat(cloudParameter.getName()).isEqualTo(paramName);
        
    }
    
    static Stream<Arguments> provideGetParameterExceptions() {
        return Stream.of(
            Arguments.of(
                SsmException.builder().message("error1").build(),
                "Failed to get parameter"
            ),
            Arguments.of(
                SsmException.builder().message("another error").build(),
                "Failed to get parameter"
            )
        );
    }
    
    @ParameterizedTest
    @MethodSource("provideGetParameterExceptions")
    void getParameter_throwsParameterStoreException_onSsmException(SsmException exception, String expectedMessage) {
        when(ssmClient.getParameter(any(GetParameterRequest.class))).thenThrow(exception);
        
        ParameterStoreException thrown = assertThrows(
            ParameterStoreException.class,
            () -> ssmParameterStore.getParameter("param")
        );
        assertThat(thrown).hasMessageContaining(expectedMessage);
    }
    
    static Stream<PutParameterRequest> providePutParameterRequests() {
        return Stream.of(
            PutParameterRequest.builder().name("param1").value("value1").type("String").overwrite(false).build(),
            PutParameterRequest.builder().name("param2").value("value2").type("SecureString").overwrite(true).build(),
            PutParameterRequest.builder().name("param3").value("value3").type("StringList").overwrite(false).build()
        );
    }
    
    
    @ParameterizedTest
    @MethodSource("providePutParameterRequests")
    void testPutParameter(PutParameterRequest request) {
        when(ssmClient.putParameter(any(PutParameterRequest.class)))
            .thenReturn(PutParameterResponse.builder().build());
        
        ssmParameterStore.putParameter(
            request.name(),
            request.value(),
            com.inttra.mercury.cloudsdk.paramstore.model.ParameterType.valueOf(request.type().name()),
            request.overwrite()
        );
        
        verify(ssmClient).putParameter(any(PutParameterRequest.class));
        reset(ssmClient);
    }
    
    static Stream<Arguments> providePutParameterExceptions() {
        return Stream.of(
            Arguments.of(
                SsmException.builder().message("put error 1").build(),
                "Failed to put parameter"
            ),
            Arguments.of(
                SsmException.builder().message("put error 2").build(),
                "Failed to put parameter"
            )
        );
    }
    
    @ParameterizedTest
    @MethodSource("providePutParameterExceptions")
    void putParameter_throwsParameterStoreException_onSsmException(SsmException exception, String expectedMessage) {
        when(ssmClient.putParameter(any(PutParameterRequest.class))).thenThrow(exception);
        
        ParameterStoreException thrown = assertThrows(
            ParameterStoreException.class,
            () -> ssmParameterStore.putParameter("name", "value", com.inttra.mercury.cloudsdk.paramstore.model.ParameterType.STRING, true)
        );
        assertThat(thrown).hasMessageContaining(expectedMessage);
    }    
    
    @Test
    void putParameter_withOverwrite() {
        String paramName = "testParam";
        String paramValue = "testValue";
        
        com.inttra.mercury.cloudsdk.paramstore.model.ParameterType paramType = com.inttra.mercury.cloudsdk.paramstore.model.ParameterType.STRING;
        
        boolean overwrite = true;
        
        when(ssmClient.putParameter(any(PutParameterRequest.class)))
            .thenReturn(PutParameterResponse.builder().build());
        
        ssmParameterStore.putParameter(paramName, paramValue, paramType, overwrite);
        
        ArgumentCaptor<PutParameterRequest> requestCaptor = ArgumentCaptor.forClass(PutParameterRequest.class);
        verify(ssmClient).putParameter(requestCaptor.capture());
        
        PutParameterRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.name()).isEqualTo(paramName);
        assertThat(capturedRequest.value()).isEqualTo(paramValue);
        assertThat(String.valueOf(capturedRequest.type())).isEqualTo("String"); 
        assertThat(capturedRequest.overwrite()).isEqualTo(overwrite);
    }
    
    @Test
    void getParametersByPath_withMultiplePages() {
        String path = "/test/path";
        boolean recursive = true;
        boolean decryption = true;
        
        Parameter param1 = Parameter.builder()
            .name("param1")
            .value("value1")
            .build();
        
        Parameter param2 = Parameter.builder()
            .name("param2")
            .value("value2")
            .build();
        
        GetParametersByPathResponse firstResponse = GetParametersByPathResponse.builder()
            .parameters(param1)
            .nextToken("nextToken")
            .build();
        
        GetParametersByPathResponse secondResponse = GetParametersByPathResponse.builder()
            .parameters(param2)
            .build();
        
        when(ssmClient.getParametersByPath(any(GetParametersByPathRequest.class)))
            .thenReturn(firstResponse)
            .thenReturn(secondResponse);
        
        List<CloudParameter> parameters = ssmParameterStore.getParametersByPath(path, recursive, decryption);
        
        ArgumentCaptor<GetParametersByPathRequest> requestCaptor = ArgumentCaptor.forClass(GetParametersByPathRequest.class);
        verify(ssmClient, times(2)).getParametersByPath(requestCaptor.capture());
        
        List<GetParametersByPathRequest> capturedRequests = requestCaptor.getAllValues();
        assertThat(capturedRequests.get(0).path()).isEqualTo(path);
        assertThat(capturedRequests.get(0).recursive()).isEqualTo(recursive);
        assertThat(capturedRequests.get(0).withDecryption()).isEqualTo(decryption);
        assertThat(capturedRequests.get(0).nextToken()).isNull();
        
        assertThat(capturedRequests.get(1).nextToken()).isEqualTo("nextToken");
        
        assertThat(parameters).hasSize(2);
        assertThat(parameters.get(0).getName()).isEqualTo("param1");
        assertThat(parameters.get(1).getName()).isEqualTo("param2");
    }
    
    @Test
    void getParametersByPath_throwsParameterStoreException_onSsmException() {
        when(ssmClient.getParametersByPath(any(GetParametersByPathRequest.class)))
            .thenThrow(SsmException.builder().message("error").build());
        assertThatThrownBy(() -> ssmParameterStore.getParametersByPath("/path"))
            .isInstanceOf(ParameterStoreException.class)
            .hasMessageContaining("Failed to get parameters by path");
    }
    
    @Test
    void getParametersByPath_withEmptyResponse() {
        String path = "/test/path";
        boolean recursive = false;
        boolean decryption = false;
        
        GetParametersByPathResponse response = GetParametersByPathResponse.builder()
            .parameters(Collections.emptyList())
            .build();
        
        when(ssmClient.getParametersByPath(any(GetParametersByPathRequest.class)))
            .thenReturn(response);
        
        List<CloudParameter> parameters = ssmParameterStore.getParametersByPath(path, recursive, decryption);
        
        verify(ssmClient).getParametersByPath(any(GetParametersByPathRequest.class));
        assertThat(parameters).isEmpty();
    }
    
    @Test
    void loadConfigFromYamlWithSsmPlaceholders() {
        String paramName = "testParam";
        String paramValue = "testValue";
        Parameter ssmParameter = Parameter.builder()
            .name(paramName)
            .value(paramValue)
            .type(ParameterType.STRING.name())
            .build();
        
        GetParameterResponse response = GetParameterResponse.builder()
            .parameter(ssmParameter).build();
        
        when(ssmClient.getParameter(any(GetParameterRequest.class))).thenReturn(response);
        
        // Load YAML file
        Yaml yaml = new Yaml();
        InputStream inputStream = this.getClass()
            .getClassLoader()
            .getResourceAsStream("test-config.yaml"); 
        
        Map<String, Object> config = yaml.load(inputStream);
        
        // Verify that the config loaded correctly
        assertThat(config).isNotNull();
                
        ssmParameterStore.replacePlaceholders(config);
        
        // Assert that the placeholder has been replaced with the actual value
        Map<String, Object> databaseConfig = (Map<String, Object>) config.get("database");
        assertThat(databaseConfig.get("url")).isEqualTo(paramValue);
    }
    
    @Test
    void loadConfigFromYamlWithMultiplePlaceholdersInValue() {
        String paramName1 = "param1";
        String paramValue1 = "value1";
        String paramName2 = "param2";
        String paramValue2 = "value2";
        
        Parameter param1 = Parameter.builder()
            .name(paramName1)
            .value(paramValue1)
            .type(ParameterType.STRING)
            .build();
        Parameter param2 = Parameter.builder()
            .name(paramName2)
            .value(paramValue2)
            .type(ParameterType.STRING)
            .build();
        
        GetParameterResponse response1 = GetParameterResponse.builder()
            .parameter(param1)
            .build();
        GetParameterResponse response2 = GetParameterResponse.builder()
            .parameter(param2)
            .build();
        
        when(ssmClient.getParameter(GetParameterRequest.builder()
            .name(paramName1)
            .withDecryption(true)
            .build()))
            .thenReturn(response1);
        when(ssmClient.getParameter(GetParameterRequest.builder()
            .name(paramName2)
            .withDecryption(true)
            .build()))
            .thenReturn(response2);
        
        Yaml yaml = new Yaml();
        InputStream inputStream = this.getClass()
            .getClassLoader()
            .getResourceAsStream("multi-placeholder-config.yaml");
        
        Map<String, Object> config = yaml.load(inputStream);
        assertThat(config).isNotNull();
        
        ssmParameterStore.replacePlaceholders(config);
        
        Map<String, Object> databaseConfig = (Map<String, Object>) config.get("database");
        assertThat(databaseConfig.get("url")).isEqualTo(paramValue1 + ":" + paramValue2);
    }
    
    @Test
    void loadConfigFromYamlWithUnsupportedPlaceholderFormat() {
        
        Yaml yaml = new Yaml();
        InputStream inputStream = this.getClass()
            .getClassLoader()
            .getResourceAsStream("unsupported-placeholder-config.yaml"); // Create a YAML file with unsupported placeholders
        
        Map<String, Object> config = yaml.load(inputStream);
        
        assertThat(config).isNotNull();
        
        ssmParameterStore.replacePlaceholders(config);
        
        Map<String, Object> databaseConfig = (Map<String, Object>) config.get("database");
        assertThat(databaseConfig.get("url")).isEqualTo("${ssm:unsupported}"); // Placeholder remains unchanged
    }
    
    
    @Test
    void loadConfigFromEmptyYaml() {
        Yaml yaml = new Yaml();
        InputStream inputStream = this.getClass()
            .getClassLoader()
            .getResourceAsStream("empty-config.yaml"); // Create an empty YAML file
        
        Map<String, Object> config = yaml.load(inputStream);
        
        assertThat(config).isNullOrEmpty(); 
    }
    
    @Test
    void replacePlaceholders_withNestedMap() {
        Map<String, Object> config = new HashMap<>();
        Map<String, Object> nested = new HashMap<>();
        nested.put("key", "${awsps:nestedParam}");
        config.put("outer", nested);
        
        Parameter ssmParameter = Parameter.builder()
            .name("nestedParam")
            .value("nestedValue")
            .type(com.inttra.mercury.cloudsdk.paramstore.model.ParameterType.STRING.name())
            .build();
        GetParameterResponse response = GetParameterResponse.builder()
            .parameter(ssmParameter)
            .build();
        when(ssmClient.getParameter(any(GetParameterRequest.class))).thenReturn(response);
        
        ssmParameterStore.replacePlaceholders(config);
        assertThat(((Map<?, ?>) config.get("outer")).get("key")).isEqualTo("nestedValue");
    }
    
    @Test
    void replacePlaceholders_noPlaceholders() {
        Map<String, Object> config = new HashMap<>();
        config.put("plain", "value");
        ssmParameterStore.replacePlaceholders(config);
        assertThat(config.get("plain")).isEqualTo("value");
    }
    
    @Test
    void replacePlaceholders_nullOrEmptyMap() {
        // Should not throw any exception when input is null
        assertDoesNotThrow(() -> ssmParameterStore.replacePlaceholders(null));
        
        // Should not throw exception and should leave the map unchanged when input is empty
        Map<String, Object> emptyMap = new HashMap<>();
        assertDoesNotThrow(() -> ssmParameterStore.replacePlaceholders(emptyMap));
        assertThat(emptyMap).isEmpty();
    }
    
    @Test
    void replacePlaceholders_withCustomTransformation() {
        ParameterTransformation custom = new ParameterTransformation() {
            @Override
            public Pattern getPattern() {
                return Pattern.compile("\\$\\{custom:(.+?)}");
            }
            @Override
            public Optional<String> transform(String placeholder, ParameterStore store) {
                return Optional.of("customValue");
            }
        };
        SsmParameterStore store = new SsmParameterStore(ssmClient, List.of(custom));
        Map<String, Object> config = new HashMap<>();
        config.put("key", "${custom:foo}");
        store.replacePlaceholders(config);
        assertThat(config.get("key")).isEqualTo("customValue");
    }
}

