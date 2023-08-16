package com.inttra.mercury.config;

import com.amazonaws.services.simplesystemsmanagement.AWSSimpleSystemsManagement;
import com.amazonaws.services.simplesystemsmanagement.model.GetParametersRequest;
import com.amazonaws.services.simplesystemsmanagement.model.GetParametersResult;
import com.amazonaws.services.simplesystemsmanagement.model.Parameter;
import org.junit.Before;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class ParameterStoreLookupTest {
    private ParameterStoreLookup parameterStoreLookup;
    private AWSSimpleSystemsManagement ssmClient;

    @Before
    public void setUp() {
        ssmClient = mock(AWSSimpleSystemsManagement.class);
        parameterStoreLookup = new ParameterStoreLookup(ssmClient);
    }

    @Test
    public void shouldCallbackWithParamValueIfPrefixed() {
        // given
        String parameterKey = "/inttra/int/app/password";
        final  GetParametersRequest getParametersRequest = new GetParametersRequest()
                .withNames(parameterKey)
                .withWithDecryption(true);
        given(ssmClient.getParameters(any(GetParametersRequest.class)))
                .willThrow(new IllegalArgumentException("Argument is not eq to " + getParametersRequest));
        given(ssmClient.getParameters(eq(getParametersRequest)))
                .willReturn(new GetParametersResult()
                    .withInvalidParameters()
                    .withParameters(new Parameter()
                            .withValue("secret")));

        // when
        String parameterValue = parameterStoreLookup.lookup(parameterKey);
        assertThat(parameterValue).isEqualTo("secret");

        // then
        verify(ssmClient).getParameters(getParametersRequest);
    }

    @Test
    public void shouldFailFastIfParameterIsInvalid() {
        given(ssmClient.getParameters(any(GetParametersRequest.class)))
                .willReturn(new GetParametersResult().withInvalidParameters("/invalid/param"));

        // then
        assertThatThrownBy(() -> parameterStoreLookup.lookup("/invalid/param"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Invalid parameters requested from AWS Parameter Store: [/invalid/param]");

        verify(ssmClient).getParameters(any());
    }

}
