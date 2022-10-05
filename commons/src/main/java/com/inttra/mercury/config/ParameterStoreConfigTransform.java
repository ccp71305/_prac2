package com.inttra.mercury.config;

import org.apache.commons.lang3.text.StrLookup;
import org.apache.commons.lang3.text.StrMatcher;
import org.apache.commons.lang3.text.StrSubstitutor;

import java.util.function.Function;

/**
 * Allows to substitute placeholders like ${awsps:/parameter/store/key} with value from Parameter Store
 */
public class ParameterStoreConfigTransform implements Function<String, String> {
    public static final StrMatcher AWS_PARAM_STORE_PREFIX = StrMatcher.stringMatcher("${awsps:");
    private final StrSubstitutor strSubstitutor;

    public ParameterStoreConfigTransform(StrLookup<String> parameterStoreLookup) {
        strSubstitutor = new StrSubstitutor(parameterStoreLookup, AWS_PARAM_STORE_PREFIX,
                StrSubstitutor.DEFAULT_SUFFIX, StrSubstitutor.DEFAULT_ESCAPE);
    }

    @Override
    public String apply(String config) {
        return strSubstitutor.replace(config);
    }
}
