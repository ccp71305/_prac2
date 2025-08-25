package com.inttra.mercury.networkservices.integrationprofileformat;

import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormat;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormatAttribute;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormatRequestParams;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of IntegrationProfileFormatService that provides integration profile format operations
 * by interfacing with the centralized NetworkServices.
 *
 * This client implementation handles:
 * - Integration profile format data retrieval with local caching for performance optimization
 * - Parameter-based filtering with dynamic query parameter construction
 * - Individual format lookup by ID with validation
 * - Default value management and attribute initialization for format configurations
 * - Service endpoint configuration and error handling
 *
 * The implementation uses local caching to improve performance and reduce
 * network calls to the centralized services. All cache configurations use
 * 30-minute expiration with configurable maximum cache sizes.
 */
@Slf4j
@Singleton
public class IntegrationProfileFormatServiceImpl implements IntegrationProfileFormatService {
    // Cache names for different integration profile format operations
    public static final String INTEGRATION_PROFILE_FORMAT_PARAM_CACHE = "INTEGRATION_PROFILE_FORMAT_PARAM_CACHE";
    public static final String INTEGRATION_PROFILE_FORMAT_ID_CACHE = "INTEGRATION_PROFILE_FORMAT_ID_CACHE";

    // Service key for NetworkService endpoint configuration
    private final String IPF_SERVICE_KEY = "integrationprofileformat-service";

    // Service client and configuration dependencies
    private final ServiceClient client;
    private final ServiceDefinition serviceDefinition;

    /**
     * Constructor that initializes the service with required dependencies.
     * Sets up service definition and client for making HTTP requests to the centralized service.
     *
     * @param serviceDefinition service definition for integration profile format operations
     * @param client the service client for making HTTP requests
     */
    @Inject
    public IntegrationProfileFormatServiceImpl(@Named(IPF_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                                               final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
    }

    /**
     * {@inheritDoc}
     *
     * This implementation constructs query parameters from the request params object
     * and fetches matching integration profile formats from the centralized service.
     * Results are processed to apply default values and filtered for non-null entries.
     * Results are cached locally for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = INTEGRATION_PROFILE_FORMAT_PARAM_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<IntegrationProfileFormat> getIntegrationProfileFormat(IntegrationProfileFormatRequestParams params)  {
        // Build query parameters from the request params
        final MultivaluedHashMap<String, Object> paramsMap = new MultivaluedHashMap<>();

        if (params != null) {
            // Add non-null parameters to the query map
            if (params.getIntegrationProfileId() != null) {
                paramsMap.putSingle("integrationProfileId", params.getIntegrationProfileId());
            }
            if (params.getFormat() != null) {
                paramsMap.putSingle("format", params.getFormat());
            }
            if (params.getEnvelopeVersion() != null) {
                paramsMap.putSingle("envelopeVersion", params.getEnvelopeVersion());
            }
            // Always include active parameter (defaults to true)
            paramsMap.putSingle("active", params.isActive());
        }

        // Call the centralized integration profile format service
        Optional<List<IntegrationProfileFormat>> integrationProfileFormatList = client.get(serviceDefinition.getPreppedUri(), paramsMap, new GenericType<List<IntegrationProfileFormat>>(){});

        // Process the results to apply default values and filter out null entries
        return integrationProfileFormatList
                .map(ipfList ->{
                    return ipfList
                            .stream()
                            .map(ipf -> {return getAndSetDefaultValues(Optional.ofNullable(ipf));})
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());
                })
                .orElse(Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     *
     * This implementation validates the input ID parameter and fetches individual
     * integration profile format data from the centralized service with local caching enabled.
     * Applies default value processing before returning the result.
     * Returns null for invalid input or when format is not found.
     */
    @Override
    @WithLocalCache(cacheName = INTEGRATION_PROFILE_FORMAT_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public IntegrationProfileFormat getIntegrationProfileFormat(String id) {
        // Validate input parameter before making service call
        if (Strings.isNullOrEmpty(id)) {
            log.warn("Integration Profile Format ID cannot be blank");
            return null;
        }

        // Call the centralized service with the ID appended to the URI and apply default values
        return getAndSetDefaultValues(client.get(serviceDefinition.getPreppedUri() + id, null, IntegrationProfileFormat.class));
    }

    /**
     * Private helper method that processes integration profile format objects to set default values
     * for missing attributes. This ensures consistent behavior across all format configurations.
     *
     * @param optionalIntegrationProfileFormat the optional integration profile format to process
     * @return processed IntegrationProfileFormat with default values applied, null if input was empty
     */
   private IntegrationProfileFormat getAndSetDefaultValues(Optional<IntegrationProfileFormat> optionalIntegrationProfileFormat) {
        // Return null if the optional is empty
        if (optionalIntegrationProfileFormat.isEmpty()) {
            return null;
        }

        IntegrationProfileFormat ipf = optionalIntegrationProfileFormat.get();

        // Initialize attributes list if it's null to prevent NullPointerException
        if (ipf.getIntegrationProfileFormatAttributes() == null) {
            ipf.setIntegrationProfileFormatAttributes(new ArrayList<>());
        }

        // Add default transactionsPerFile attribute if missing
        if (ipf.getTransactionsPerFile() == null) {
            ipf.getIntegrationProfileFormatAttributes().add(
                IntegrationProfileFormatAttribute.builder()
                    .integrationProfileFormatAttributeId(-1)
                    .code(IntegrationProfileFormatAttribute.ATTRIBUTES.transactionsPerFile.name())
                    .value("1")
                    .build()
            );
        }

        // Add default timeLimitInMinutes attribute if missing
        if (ipf.getTimeLimitInMinutes() == null) {
            ipf.getIntegrationProfileFormatAttributes().add(
                    IntegrationProfileFormatAttribute.builder()
                            .integrationProfileFormatAttributeId(-1)
                            .code(IntegrationProfileFormatAttribute.ATTRIBUTES.timeLimitInMinutes.name())
                            .value("1")
                            .build()
            );
        }

        return ipf;
    }
}
