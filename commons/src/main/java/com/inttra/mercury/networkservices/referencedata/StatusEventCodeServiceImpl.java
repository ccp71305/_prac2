package com.inttra.mercury.networkservices.referencedata;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.referencedata.model.StatusEventCode;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_60_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of StatusEventCodeService that provides status event code reference data operations.
 * This client implementation communicates with the centralized NetworkServices to retrieve
 * status event code information with caching support for performance optimization.
 *
 * Features:
 * - Local caching with 60-minute expiration for event codes
 * - Bulk retrieval of all available event codes
 * - Input validation and error handling
 * - Integration with centralized reference data services
 * - Singleton pattern for efficient resource usage
 */
@Slf4j
@Singleton
public class StatusEventCodeServiceImpl implements StatusEventCodeService {

    private static final String STATUS_EVENT_CODE_SERVICE_KEY = "reference-data-statuseventcode-service";
    public static final String STATUS_EVENT_CODE_LIST_CACHE = "STATUS_EVENT_CODE_LIST_CACHE";
    public static final String STATUS_EVENT_CODE_CACHE = "STATUS_EVENT_CODE_CACHE";

    private final ServiceClient client;
    private final ServiceDefinition statusEventCodeDefinition;

    /**
     * Constructor for dependency injection of required service components.
     *
     * @param statusEventCodeDefinition service definition for status event code endpoints
     * @param client HTTP service client for making requests to NetworkServices
     */
    @Inject
    public StatusEventCodeServiceImpl(@Named(STATUS_EVENT_CODE_SERVICE_KEY) final ServiceDefinition statusEventCodeDefinition, final ServiceClient client) {
        this.client = client;
        this.statusEventCodeDefinition = statusEventCodeDefinition;
    }

    /**
     * Retrieves all available status event codes from the centralized service.
     * This method fetches the complete list and extracts event code strings for enumeration.
     * Results are cached locally for 60 minutes to improve performance.
     *
     * @return Set of all available status event code strings, empty set if none found
     */
    @Override
    @WithLocalCache(cacheName = STATUS_EVENT_CODE_LIST_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN)
    public Set<String> getAllStatusEventCodes(){
        log.debug("Fetching all status event codes from centralized service");

        // Make HTTP GET request to retrieve all status event codes
        Optional<List<StatusEventCode>> statusEventCodeList = client.get(statusEventCodeDefinition.getUri(), null, new GenericType<List<StatusEventCode>>(){});

        // Extract event code strings from the response and return as set
        Set<String> eventCodes = statusEventCodeList.orElse(Collections.emptyList())
                .stream()
                .map(StatusEventCode::getEventCode)
                .collect(Collectors.toSet());

        log.debug("Retrieved {} status event codes", eventCodes.size());
        return eventCodes;
    }

    /**
     * Retrieves detailed status event code information by event code with local caching.
     * Validates input parameter and makes HTTP request to centralized service.
     *
     * @param eventCode the event code to lookup
     * @return Optional containing StatusEventCode if found, empty if not found or invalid input
     */
    @Override
    @WithLocalCache(cacheName = STATUS_EVENT_CODE_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN)
    public Optional<StatusEventCode> getStatusEventCode(String eventCode){
        // Validate input parameter before making service call
        if (StringUtils.isBlank(eventCode)) {
            log.debug("Event code is blank or null, returning empty result");
            return Optional.empty();
        }

        // Prepare query parameters for the service request
        final MultivaluedHashMap<String, String> params = new MultivaluedHashMap<>();
        params.add("eventCode", eventCode);

        // Make HTTP GET request to the centralized reference data service
        log.debug("Fetching status event code for eventCode: {}", eventCode);
        Optional<List<StatusEventCode>> statusEventCodeList = client.get(statusEventCodeDefinition.getUri(), params, new GenericType<List<StatusEventCode>>(){});

        // Extract first result from the list response, handling empty or null results
        return statusEventCodeList.flatMap(statusEventCode -> {
            if (statusEventCode.isEmpty() || statusEventCode.get(0) == null) {
                log.debug("No status event code found for eventCode: {}", eventCode);
                return Optional.empty();
            }
            log.debug("Found status event code for eventCode: {}", eventCode);
            return Optional.of(statusEventCode.get(0));
        });
    }
}
