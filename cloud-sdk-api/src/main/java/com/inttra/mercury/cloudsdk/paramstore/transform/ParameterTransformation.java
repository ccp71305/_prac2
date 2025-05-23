package com.inttra.mercury.cloudsdk.paramstore.transform;

import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;

import java.util.regex.Pattern;
import java.util.Optional;

public interface ParameterTransformation {
    Pattern getPattern();
    Optional<String> transform(String placeholder, ParameterStore parameterStore);
}
