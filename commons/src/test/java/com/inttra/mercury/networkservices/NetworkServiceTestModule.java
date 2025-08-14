package com.inttra.mercury.networkservices;

import com.google.inject.AbstractModule;
import com.google.inject.name.Names;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;

import java.util.Map;

/**
 * Generic test module for all network services that provides common dependency injection configuration.
 * This module can be reused across different network service tests to avoid code duplication.
 * Supports multiple service definitions for services that require multiple endpoints.
 */
public class NetworkServiceTestModule extends AbstractModule {

    private final ServiceClient serviceClient;
    private final Map<String, String> serviceKeyToUriMap;

    /**
     * Constructor for multiple service definitions
     *
     * @param serviceClient the ServiceClient instance to bind
     * @param serviceKeyToUriMap map of service keys to their URIs
     */
    public NetworkServiceTestModule(ServiceClient serviceClient, Map<String, String> serviceKeyToUriMap) {
        this.serviceClient = serviceClient;
        this.serviceKeyToUriMap = serviceKeyToUriMap;
    }

    /**
     * Constructor for single service definition
     *
     * @param serviceClient the ServiceClient instance to bind
     * @param serviceKey the service key for named binding
     * @param serviceUri the service URI
     */
    public NetworkServiceTestModule(ServiceClient serviceClient, String serviceKey, String serviceUri) {
        this.serviceClient = serviceClient;
        this.serviceKeyToUriMap = Map.of(serviceKey, serviceUri);
    }

    @Override
    protected void configure() {
        // Bind the ServiceClient instance
        bind(ServiceClient.class).toInstance(serviceClient);

        // Create and bind ServiceDefinition instances with proper name annotations
        serviceKeyToUriMap.forEach((serviceKey, serviceUri) -> {
            ServiceDefinition serviceDefinition = ServiceDefinition.builder()
                    .uri(serviceUri)
                    .build();

            bind(ServiceDefinition.class)
                    .annotatedWith(Names.named(serviceKey))
                    .toInstance(serviceDefinition);
        });
    }

    // ========================= CUSTOM SERVICE FACTORIES =========================

    /**
     * Factory method for creating a custom service test module
     *
     * @param serviceClient the ServiceClient instance
     * @param serviceKey the service key for named binding
     * @param serviceUri the service URI
     * @return NetworkServiceTestModule configured for the custom service
     */
    public static NetworkServiceTestModule forCustomService(ServiceClient serviceClient, String serviceKey, String serviceUri) {
        return new NetworkServiceTestModule(serviceClient, serviceKey, serviceUri);
    }
}
