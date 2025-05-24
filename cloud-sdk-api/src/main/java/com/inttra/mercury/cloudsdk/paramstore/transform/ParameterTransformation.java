package com.inttra.mercury.cloudsdk.paramstore.transform;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;

import java.util.regex.Pattern;
import java.util.Optional;

/**
 * Interface for defining parameter transformation logic.
 * Provides methods to retrieve a pattern for matching placeholders
 * and to transform placeholders into their resolved values.
 */
public interface ParameterTransformation {
    /**
     * Retrieves the regular expression pattern used to identify placeholders
     * that this transformation can process.
     *
     * @return A {@link Pattern} object representing the placeholder matching pattern.
     */
    Pattern getPattern();
    
    /**
     * Transforms a given placeholder into its resolved value using the provided
     * {@link CloudParameterStore}.
     *
     * @param placeholder The placeholder string to be transformed.
     * @param cloudParameterStore The {@link CloudParameterStore} used to resolve the placeholder.
     * @return An {@link Optional} containing the resolved value if the transformation is successful,
     *         or an empty {@link Optional} if the transformation cannot be performed.
     */
    Optional<String> transform(String placeholder, CloudParameterStore cloudParameterStore);
}
