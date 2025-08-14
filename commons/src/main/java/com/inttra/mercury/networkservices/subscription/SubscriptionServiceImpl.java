package com.inttra.mercury.networkservices.subscription;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.subscription.model.ModuleType;
import com.inttra.mercury.networkservices.subscription.model.Subscription;
import jakarta.ws.rs.core.GenericType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of SubscriptionService that provides subscription management operations.
 * This client implementation communicates with the centralized NetworkServices to retrieve
 * subscription information with comprehensive caching support for performance optimization.
 *
 * Features:
 * - Local caching with 30-minute expiration for all subscription operations
 * - Input validation and error handling
 * - Integration with centralized subscription services
 * - Singleton pattern for efficient resource usage
 * - Metrics enabled caching for monitoring and performance analysis
 * - Dynamic URI construction based on module types and identifiers
 */
@Slf4j
@Singleton
public class SubscriptionServiceImpl implements SubscriptionService {

    public static final String SUBSCRIPTION_BY_COMPANY_ID_CACHE = "SUBSCRIPTION_BY_COMPANY_ID_CACHE";
    public static final String SUBSCRIPTION_CACHE = "SUBSCRIPTION_CACHE";
    public static final String SUBSCRIPTION_BY_HASH = "SUBSCRIPTION_BY_HASH";
    public static final String SUBSCRIPTION_BY_EDI_ID_CACHE = "SUBSCRIPTION_BY_EDI_ID_CACHE";
    private final String SUBSCRIPTION_SERVICE_KEY = "subscription-service";

    private final ServiceClient client;
    private final ServiceDefinition serviceDefinition;

    /**
     * Constructor for dependency injection of required service components.
     *
     * @param serviceDefinition service definition for subscription endpoints
     * @param client HTTP service client for making requests to NetworkServices
     */
    @Inject
    public SubscriptionServiceImpl(@Named(SUBSCRIPTION_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                                   final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
    }

    /**
     * Retrieves subscriptions by company ID for a specific module type with local caching.
     * Constructs dynamic URI based on module type and company ID, then makes HTTP request
     * to the centralized subscription service.
     *
     * @param moduleType the module type to filter subscriptions
     * @param inttraCompanyId the INTTRA company ID to search for
     * @return List of subscriptions matching the criteria, cached for 30 minutes
     */
    @Override
    @WithLocalCache(cacheName = SUBSCRIPTION_BY_COMPANY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<Subscription> getSubscriptionsByCompanyId(ModuleType moduleType, String inttraCompanyId) {
        // Construct service URI with module type and optional company ID
        String serviceUri = serviceDefinition.getPreppedUri() + moduleType.name() + (inttraCompanyId != null ? ("/" + inttraCompanyId) : "");
        log.debug("Fetching subscriptions by company ID for moduleType: {}, companyId: {}", moduleType, inttraCompanyId);
        return sendRequest(serviceUri);
    }

    /**
     * Retrieves all subscriptions for a specific module type with local caching.
     * Constructs URI based on module type and fetches all subscription configurations
     * from the centralized service.
     *
     * @param moduleType the module type to retrieve subscriptions for
     * @return List of all subscriptions for the module type, cached for 30 minutes
     */
    @Override
    @WithLocalCache(cacheName = SUBSCRIPTION_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<Subscription> getSubscriptions(ModuleType moduleType) {
        // Construct service URI with module type only
        String serviceUri = serviceDefinition.getPreppedUri() + moduleType.name();
        log.debug("Fetching all subscriptions for moduleType: {}", moduleType);
        return sendRequest(serviceUri);
    }

    /**
     * Retrieves a specific subscription by its unique hash key with local caching.
     * Validates input parameter and makes direct HTTP request to centralized service
     * using the subscription-specific endpoint.
     *
     * @param hashKey the unique hash key identifier for the subscription
     * @return Subscription object if found, null if not found or invalid input
     */
    @Override
    @WithLocalCache(cacheName = SUBSCRIPTION_BY_HASH, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Subscription findByHashKey(String hashKey) {
        // Validate input parameter before making service call
        if (StringUtils.isBlank(hashKey)) {
            log.warn("HashKey must be provided for subscription lookup");
            return null;
        }

        // Construct service URI for specific subscription lookup
        String serviceUri = serviceDefinition.getPreppedUri() + "subscription/" + hashKey;
        log.debug("Fetching subscription by hashKey: {}", hashKey);
        return client.get(serviceUri, null, Subscription.class).orElse(null);
    }

    /**
     * Retrieves subscriptions by EDI ID for a specific module type with local caching.
     * Constructs dynamic URI with module type and EDI ID, then makes HTTP request
     * to the centralized subscription service.
     *
     * @param moduleType the module type to filter subscriptions
     * @param ediId the EDI ID to search for
     * @return List of subscriptions matching the criteria, cached for 30 minutes
     */
    @Override
    @WithLocalCache(cacheName = SUBSCRIPTION_BY_EDI_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<Subscription> getSubscriptionsByEdiId(ModuleType moduleType, String ediId) {
        // Construct service URI with module type and EDI ID path
        String serviceUri = serviceDefinition.getPreppedUri() + moduleType.name() + "/ediid" + (ediId != null ? ("/" + ediId) : "");

        log.debug("Fetching subscriptions by EDI ID for moduleType: {}, ediId: {}", moduleType, ediId);
        return sendRequest(serviceUri);
    }

    /**
     * Common method for sending HTTP GET requests to the subscription service.
     * Handles HTTP communication and response processing with proper error handling.
     * Returns empty list if service call fails or returns no data.
     *
     * @param serviceUri the complete URI for the service request
     * @return List of subscriptions from service response, empty list if error or no data
     */
    private List<Subscription> sendRequest(String serviceUri) {
        log.debug("Making HTTP GET request to subscription service URI: {}", serviceUri);
        return client.get(serviceUri, null, new GenericType<List<Subscription>>(){}).orElse(Collections.emptyList());
    }
}
