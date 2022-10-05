package com.inttra.mercury.config;

import com.amazonaws.services.simplesystemsmanagement.AWSSimpleSystemsManagement;
import com.amazonaws.services.simplesystemsmanagement.AWSSimpleSystemsManagementClientBuilder;
import com.amazonaws.services.simplesystemsmanagement.model.GetParametersRequest;
import com.amazonaws.services.simplesystemsmanagement.model.GetParametersResult;
import com.amazonaws.services.simplesystemsmanagement.model.Parameter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.text.StrLookup;

import java.util.List;

/**
 * SSM - Simple System Manager, allows to keep encrypted sensitive data in Parameter Store (ec2 -> Parameter Store)
 * For retrieving sensitive data AWS role should have an access to IAM -> Encrypted Key.
 * <p>
 * If parameter starts with PARAMETER_PREFIX then it is managed by AWS Parameter Store,
 * value will be fetched and returned.
 * <p>
 * If parameter is not prefixed, it is considered as plain-text.
 */
@Slf4j
public class ParameterStoreLookup extends StrLookup<String> {
    private final AWSSimpleSystemsManagement ssmClient;

    public ParameterStoreLookup() {
        this.ssmClient = AWSSimpleSystemsManagementClientBuilder.defaultClient();
    }

    public ParameterStoreLookup(AWSSimpleSystemsManagement ssmClient) {
        this.ssmClient = ssmClient;
    }

    /**
     * @param parameterName - If parameter starts with PARAMETER_PREFIX then parameter value passed to back.
     *                      Otherwise returned parameterName
     */
    public String lookup(String parameterName) {
        if (StringUtils.isBlank(parameterName)) {
            throw new RuntimeException("AWS Parameter Store managed variable cannot be blank");
        }
        List<Parameter> parameters = fetchParameters(parameterName);
        return parameters.stream()
                .findFirst().map(Parameter::getValue)
                .orElseThrow(() -> new RuntimeException("AWS Parameter Store didn't return any value"));
    }

    private List<Parameter> fetchParameters(String parameterKey) {
        GetParametersRequest parametersRequest = new GetParametersRequest()
                .withNames(parameterKey)
                .withWithDecryption(true);
        GetParametersResult parametersResult = ssmClient.getParameters(parametersRequest);
        validateResult(parametersResult);
        return parametersResult.getParameters();
    }

    private void validateResult(GetParametersResult parametersResult) {
        List<String> invalidParameters = parametersResult.getInvalidParameters();
        if (invalidParameters != null && !invalidParameters.isEmpty()) {
            throw new RuntimeException("Invalid parameters requested from AWS Parameter Store: " + invalidParameters);
        }
    }
}
