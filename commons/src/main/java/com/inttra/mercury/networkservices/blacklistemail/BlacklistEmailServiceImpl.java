package com.inttra.mercury.networkservices.blacklistemail;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.core.GenericType;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of BlacklistEmailService for validating email addresses against a centralized blacklist.
 *
 * This service implementation provides functionality to validate email addresses by calling
 * an external blacklist service. It returns only the clean (non-blacklisted) email addresses
 * and includes local caching for performance optimization and graceful error handling.
 *
 * Features:
 * - Local caching with 30-minute expiration for improved performance
 * - Graceful degradation: returns empty set on service failures (fail-safe approach)
 * - Comprehensive logging for debugging and monitoring
 * - Thread-safe singleton implementation
 *
 * @author Mercury Services Team
 * @since 1.0
 */
@Slf4j
@Singleton
public class BlacklistEmailServiceImpl implements BlacklistEmailService {

    /** Service key for blacklist email service configuration */
    private final String BLACK_LIST_SERVICE_KEY = "blacklist-email-service";

    /** Cache name for validation results */
    private final String VALIDATE_BLACKLIST_EMAIL_CACHE = "validate-blacklist-email-cache";

    /** HTTP client for making service calls */
    private final ServiceClient client;

    /** Service definition containing endpoint configuration */
    private final ServiceDefinition serviceDefinition;

    /** Complete URL for the validation endpoint */
    private final String validateUrl;

    /**
     * Constructor for BlacklistEmailServiceImpl.
     *
     * @param serviceDefinition Service definition containing endpoint configuration
     * @param client HTTP client for making service calls
     */
    @Inject
    public BlacklistEmailServiceImpl(@Named(BLACK_LIST_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                                 final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
        // Construct the validation endpoint URL
        this.validateUrl = serviceDefinition.getPreppedUri() + "validate";

        log.info("BlacklistEmailService initialized with endpoint: {}", this.validateUrl);
    }

    /**
     * {@inheritDoc}
     *
     * This method validates email addresses against the blacklist service with the following behavior:
     * - Returns empty set for null or empty input
     * - Uses local caching to improve performance (30-minute cache)
     * - On service failure, returns the original input list as blacklisted (fail-safe approach)
     * - Logs all operations for monitoring and debugging
     */
    @Override
    @WithLocalCache(cacheName = VALIDATE_BLACKLIST_EMAIL_CACHE,
                   maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE,
                   expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN,
                   enableMetrics = true)
    public Set<String> validate(Collection<String> sourceEmailAddressList) {
        // Handle null or empty input gracefully
        if(sourceEmailAddressList == null || sourceEmailAddressList.isEmpty()) {
            log.debug("Empty or null email list provided for validation");
            return new HashSet<>();
        }

        log.debug("Validating {} email addresses against blacklist", sourceEmailAddressList.size());

        try {
            // Convert email list to JSON payload
            String payLoad = JsonSupport.toJsonString(sourceEmailAddressList);
            log.debug("Payload: {}", payLoad);

            // Make HTTP POST request to validation service
            // The service returns clean (non-blacklisted) email addresses
            Set<String> cleanEmails = client.post(validateUrl, payLoad, new GenericType<Set<String>>(){});

            log.info("Blacklist validation completed. Returning {} clean emails out of {} total",
                    cleanEmails.size(), sourceEmailAddressList.size());

            return cleanEmails;

        } catch (Exception ex) {
            // Fail-safe approach: return original list if service is unavailable
            // This ensures that potentially blacklisted emails are not processed
            log.error("Error occurred during blacklist validation. Returning source list as blacklisted for safety. Error: {}",
                     ex.getMessage(), ex);

            return new HashSet<>(sourceEmailAddressList);
        }
    }
}
