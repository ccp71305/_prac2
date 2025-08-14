package com.inttra.mercury.networkservices.integrationprofile;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.integrationprofile.model.IntegrationProfile;
import jakarta.ws.rs.core.GenericType;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jetty.util.StringUtil;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of IntegrationProfileService that provides integration profile operations
 * by interfacing with the centralized NetworkServices.
 *
 * This client implementation handles:
 * - Integration profile data retrieval with local caching for performance optimization
 * - Individual profile lookup by ID with validation
 * - Bulk profile retrieval operations
 * - Service endpoint configuration and error handling
 *
 * The implementation uses local caching to improve performance and reduce
 * network calls to the centralized services. All cache configurations use
 * 30-minute expiration with configurable maximum cache sizes.
 */
@Slf4j
@Singleton
public class IntegrationProfileServiceImpl implements IntegrationProfileService {
    // Cache names for different integration profile operations
    public static final String INTEGRATION_PROFILE_ALL_CACHE = "INTEGRATION_PROFILE_ALL_CACHE";
    public static final String INTEGRATION_PROFILE_BY_ID_CACHE = "INTEGRATION_PROFILE_BY_ID_CACHE";

    // Service key for NetworkService endpoint configuration
    private final String INTEGRATION_PROFILE_SERVICE_KEY = "integrationprofile-service";

    // Service client and configuration dependencies
    private final ServiceClient client;
    private final ServiceDefinition serviceDefinition;

    /**
     * Constructor that initializes the service with required dependencies.
     * Sets up service definition and client for making HTTP requests to the centralized service.
     *
     * @param serviceDefinition service definition for integration profile operations
     * @param client the service client for making HTTP requests
     */
    @Inject
    public IntegrationProfileServiceImpl(@Named(INTEGRATION_PROFILE_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                                         final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
    }

    /**
     * {@inheritDoc}
     *
     * This implementation fetches all integration profiles from the centralized service
     * and returns them as a list. Results are cached locally for performance optimization.
     * If the service call fails or returns empty, an empty list is returned instead of null.
     */
    @Override
    @WithLocalCache(cacheName = INTEGRATION_PROFILE_ALL_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<IntegrationProfile> getIntegrationProfiles()  {
        // Call the centralized integration profile service to get all profiles
        Optional<List<IntegrationProfile>> integrationProfileFormatList = client.get(serviceDefinition.getPreppedUri(), null, new GenericType<List<IntegrationProfile>>(){});

        // Return the list or empty list if service call fails
        return integrationProfileFormatList.orElse(Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     *
     * This implementation validates the input ID parameter and fetches individual
     * integration profile data from the centralized service with local caching enabled.
     * Returns null for invalid input or when profile is not found.
     */
    @Override
    @WithLocalCache(cacheName = INTEGRATION_PROFILE_BY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public IntegrationProfile getIntegrationProfile(String id) {
        // Validate input parameter before making service call
        if (StringUtil.isBlank(id)) {
            log.warn("Integration Profile ID cannot be blank");
            return null;
        }

        // Call the centralized service with the ID appended to the URI
        return client.get(serviceDefinition.getPreppedUri() + id, null, IntegrationProfile.class).orElse(null);
    }
}
