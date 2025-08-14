package com.inttra.mercury.networkservices.format;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.format.model.Format;
import lombok.extern.slf4j.Slf4j;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_60_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of FormatService for retrieving format information from centralized internal NetworkServices.
 *
 * This service implementation acts as a client to communicate with the internal NetworkServices.
 * It provides format lookup functionality with local caching for performance optimization.
 *
 * Key features:
 * - Local caching with 60-minute expiration for improved performance
 * - Thread-safe singleton implementation using Google Guice
 * - Comprehensive logging for debugging and monitoring
 * - HTTP client abstraction for NetworkServices communication
 *
 * @author Mercury Services Team
 * @since 1.0
 */
@Slf4j
@Singleton
public class FormatServiceImpl implements FormatService {

    /** Cache name constant for format lookup operations */
    public static final String FORMAT_CACHE = "FORMAT_CACHE";

    /** Service key for format service configuration lookup */
    private final String FORMAT_SERVICE_KEY = "format-service";

    /** HTTP client for making service calls */
    private final ServiceClient client;

    /** Service definition containing endpoint configuration */
    private final ServiceDefinition serviceDefinition;

    /**
     * Constructor for FormatServiceImpl with dependency injection.
     *
     * @param serviceDefinition Service definition containing endpoint configuration for format service
     * @param client HTTP service client for making REST API calls
     */
    @Inject
    public FormatServiceImpl(@Named(FORMAT_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                             final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
    }

    /**
     * {@inheritDoc}
     *
     * This method retrieves format information from the internal NetworkServices with the following behavior:
     * - Uses local caching with 60-minute expiration for performance optimization
     * - Makes HTTP GET request to NetworkServices endpoint with the provided ID
     * - Returns null if format is not found or service call fails
     * - Logs operations for monitoring and debugging purposes
     */
    @Override
    @WithLocalCache(cacheName = FORMAT_CACHE,
                   maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE,
                   expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN)
    public Format getFormat(String id) {
        log.debug("Retrieving format with ID: {}", id);

        try {
            // Construct the full endpoint URL by appending the format ID
            String endpoint = serviceDefinition.getPreppedUri() + id;
            log.debug("Making GET request to endpoint: {}", endpoint);

            // Make HTTP GET call to format service and return result
            // The client.get() returns Optional<Format>, we extract the value or return null
            Format format = client.get(endpoint, null, Format.class).orElse(null);

            if (format != null) {
                log.debug("Successfully retrieved format: ID={}, Code={}", format.getId(), format.getCode());
            } else {
                log.warn("No format found for ID: {}", id);
            }

            return format;

        } catch (Exception ex) {
            log.error("Error retrieving format with ID: {}. Error: {}", id, ex.getMessage(), ex);
            // Return null as fallback - calling code should handle null response appropriately
            return null;
        }
    }
}
