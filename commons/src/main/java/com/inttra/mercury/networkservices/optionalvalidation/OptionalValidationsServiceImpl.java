package com.inttra.mercury.networkservices.optionalvalidation;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.optionalvalidation.model.ModuleType;
import com.inttra.mercury.networkservices.optionalvalidation.model.OptionalValidation;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of OptionalValidationsService that provides optional validation operations
 * by interfacing with the centralized NetworkServices.
 *
 * This client implementation handles:
 * - Optional validation rule retrieval with local caching for performance optimization
 * - Dynamic URI construction based on module type and company context
 * - Service endpoint configuration and error handling
 * - Company-specific and global rule management
 *
 * The implementation uses local caching to improve performance and reduce
 * network calls to the centralized services. All cache configurations use
 * 30-minute expiration with configurable maximum cache sizes.
 */
@Singleton
public class OptionalValidationsServiceImpl implements OptionalValidationsService {

    // Cache name for optional validation operations
    public static final String OPTIONAL_VALIDATION_BY_COMPANY_ID_CACHE = "OPTIONAL_VALIDATION_BY_COMPANY_ID_CACHE";

    // Service key for NetworkService endpoint configuration
    private static final String OPTIONAL_VALIDATION_SERVICE_KEY = "optionalvalidation-service";

    // Service client and configuration dependencies
    private final ServiceClient client;
    private final ServiceDefinition serviceDefinition;

    /**
     * Constructor that initializes the service with required dependencies.
     * Sets up service definition and client for making HTTP requests to the centralized service.
     *
     * @param serviceDefinition service definition for optional validation operations
     * @param client the service client for making HTTP requests
     */
    @Inject
    public OptionalValidationsServiceImpl(@Named(OPTIONAL_VALIDATION_SERVICE_KEY) final ServiceDefinition serviceDefinition, final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
    }

    /**
     * {@inheritDoc}
     *
     * This implementation constructs a dynamic service URI based on the module type
     * and optional company ID. The URI pattern is:
     * - For company-specific rules: /{moduleType}/{companyId}
     * - For global rules: /{moduleType}
     *
     * Results are cached locally for performance optimization and empty list
     * is returned if the service call fails or returns no data.
     */
    @Override
    @WithLocalCache(cacheName = OPTIONAL_VALIDATION_BY_COMPANY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<OptionalValidation> getOptionalValidations(ModuleType moduleType, String inttraCompanyId) {
        // Construct dynamic service URI based on module type and company context
        String serviceUri = serviceDefinition.getPreppedUri() +  moduleType.name() + (inttraCompanyId != null ? ("/" + inttraCompanyId) : "");

        // Prepare empty parameters map for the service call
        final MultivaluedMap<String, Integer> params = new MultivaluedHashMap<>();

        // Call the centralized optional validation service
        Optional<List<OptionalValidation>> optionalValidations = client.get(serviceUri, params, new GenericType<List<OptionalValidation>>(){});

        // Return the list or empty list if service call fails
        return optionalValidations.orElse(Collections.emptyList());
    }
}
