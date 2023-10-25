package com.inttra.mercury.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.dropwizard.configuration.ConfigurationFactory;
import io.dropwizard.configuration.ConfigurationFactoryFactory;
import io.dropwizard.configuration.YamlConfigurationFactory;
import jakarta.validation.Validator;

public class CustomConfigurationFactoryFactory<T> implements ConfigurationFactoryFactory<T> {

    private final Class<T> realClazz;
    public CustomConfigurationFactoryFactory(Class<T> realClazz) {
        this.realClazz = realClazz;
    }

    @Override
    public ConfigurationFactory<T> create(
            Class<T>     klass,
            Validator validator,
            ObjectMapper objectMapper,
            String       propertyPrefix) {
        return new YamlConfigurationFactory<T>(
                realClazz,
                validator,
                configureObjectMapper(objectMapper.copy()),
                propertyPrefix);
    }

    /**
     * Provides additional configuration for the {@link ObjectMapper} used to read
     * the configuration. By default {@link DeserializationFeature#FAIL_ON_UNKNOWN_PROPERTIES}
     * is enabled to protect against misconfiguration.
     *
     * @param objectMapper template to be configured
     * @return configured object mapper
     */
    protected ObjectMapper configureObjectMapper(ObjectMapper objectMapper) {
        return objectMapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

}
