package com.inttra.mercury.rest;

import com.google.inject.Inject;
import com.inttra.mercury.config.ApplicationConfiguration;
import com.inttra.mercury.config.ServiceDefinition;

import java.util.List;
import java.util.Optional;

public class ServiceLocator {
    private final List<ServiceDefinition> serviceDefinitions;

    @Inject
    public ServiceLocator(final ApplicationConfiguration configuration) {
        this.serviceDefinitions = configuration.getServiceDefinitions();
    }

    public Optional<ServiceDefinition> findService(final String serviceName) {
        return serviceDefinitions.stream()
                .filter(sd -> sd.getName().equals(serviceName))
                .findAny();
    }
}
