package com.inttra.mercury.cloudsdk.paramstore.impl;

import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.ssm.model.Parameter;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SsmParameterTest {
    
    @Test
    void testGetters() {
        Parameter awsParam = mock(Parameter.class);
        when(awsParam.name()).thenReturn("paramName");
        when(awsParam.value()).thenReturn("paramValue");
        when(awsParam.typeAsString()).thenReturn("STRING");
        when(awsParam.lastModifiedDate()).thenReturn(Instant.parse("2024-01-01T00:00:00Z"));
        when(awsParam.version()).thenReturn(42L);
        when(awsParam.arn()).thenReturn("arn:aws:ssm:region:account:parameter/paramName");
        
        SsmParameter param = new SsmParameter(awsParam);
        
        assertThat(param.getName()).isEqualTo("paramName");
        assertThat(param.getValue()).isEqualTo("paramValue");
        assertThat(param.getType()).isEqualTo(CloudParameterType.STRING);
        assertThat(param.getLastModifiedDate()).isEqualTo(Instant.parse("2024-01-01T00:00:00Z"));
        assertThat(param.getVersion()).isEqualTo("42");
        assertThat(param.getArn()).isEqualTo("arn:aws:ssm:region:account:parameter/paramName");
    }
    
    @Test
    void testGetTypeUnknown() {
        Parameter awsParam = mock(Parameter.class);
        when(awsParam.typeAsString()).thenReturn("NON_EXISTENT_TYPE");
        
        SsmParameter param = new SsmParameter(awsParam);
        
        assertThat(param.getType()).isEqualTo(CloudParameterType.UNKNOWN);
    }
    
    @Test
    void testNullVersion() {
        Parameter awsParam = mock(Parameter.class);
        when(awsParam.version()).thenReturn(null);
        
        SsmParameter param = new SsmParameter(awsParam);
        
        assertThat(param.getVersion()).isNull();
    }
}
