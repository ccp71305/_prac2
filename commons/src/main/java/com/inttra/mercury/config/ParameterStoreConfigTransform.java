package com.inttra.mercury.config;

import org.apache.commons.lang3.text.StrMatcher;
import org.apache.commons.text.StringSubstitutor;
import org.apache.commons.text.lookup.StringLookup;

import java.util.function.Function;

/**
 * Transforms configuration strings by substituting AWS Parameter Store
 * placeholders
 * (e.g., {@code ${awsps:/parameter/store/key}}) with values from the parameter
 * store.
 *
 * @see StringSubstitutor
 * @see StringLookup
 * @since 2.0.0
 */
public class ParameterStoreConfigTransform implements Function<String, String> {

    private static final String PREFIX = "${awsps:";
    private static final char SUFFIX = '}';
    private static final char ESCAPE = '$';

    private final StringSubstitutor stringSubstitutor;

    /**
     * Constructs a config transform using the provided parameter store lookup.
     *
     * @param parameterStoreLookup the lookup to resolve parameter store keys
     */

    public ParameterStoreConfigTransform(StringLookup parameterStoreLookup) {
        this.stringSubstitutor = new StringSubstitutor(parameterStoreLookup, PREFIX, String.valueOf(SUFFIX), ESCAPE);
    }

    /**
     * Applies parameter store substitution to the given config string.
     *
     * @param config the configuration string
     * @return the config with parameter store values substituted
     */
    @Override
    public String apply(String config) {
        return stringSubstitutor.replace(config);
    }
}
