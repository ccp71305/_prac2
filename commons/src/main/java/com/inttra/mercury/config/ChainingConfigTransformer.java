package com.inttra.mercury.config;

import com.google.common.io.ByteStreams;
import io.dropwizard.configuration.ConfigurationSourceProvider;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

public class ChainingConfigTransformer implements ConfigurationSourceProvider {
    private final ConfigurationSourceProvider delegate;
    private final Function<String, String> transformationFunction;

    public ChainingConfigTransformer(ConfigurationSourceProvider delegate, Function<String, String> transformationFunction) {
        this.delegate = delegate;
        this.transformationFunction = transformationFunction;
    }

    @Override
    public InputStream open(String path) throws IOException {
        try (InputStream in = delegate.open(path)) {
            final String config = streamToString(in);
            final String substituted = transformationFunction.apply(config);
            return new ByteArrayInputStream(substituted.getBytes(StandardCharsets.UTF_8));
        }
    }

    private String streamToString(InputStream in) throws IOException {
        return new String(ByteStreams.toByteArray(in), StandardCharsets.UTF_8);
    }
}
