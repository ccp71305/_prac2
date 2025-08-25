package com.inttra.mercury.networkservices.participant;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.participant.model.Alias;
import com.inttra.mercury.networkservices.participant.model.ModuleType;
import com.inttra.mercury.networkservices.participant.model.NetworkParticipant;
import com.inttra.mercury.networkservices.participant.model.SubModuleEntitlement;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of NetworkParticipantService that provides network participant operations
 * by interfacing with the centralized NetworkServices.
 *
 * This client implementation handles:
 * - Network participant data retrieval with local caching for performance optimization
 * - Flexible querying with dynamic parameter construction
 * - Alias management and lookup operations
 * - Submodule entitlement queries with parent hierarchy support
 * - Service endpoint configuration and URL construction
 *
 * The implementation uses local caching to improve performance and reduce
 * network calls to the centralized services. All cache configurations use
 * 30-minute expiration with configurable maximum cache sizes.
 */
@Slf4j
@Singleton
public class NetworkParticipantServiceImpl implements NetworkParticipantService {

    // Service keys for NetworkService endpoint configuration
    private static final String NETWORK_SERVICE_KEY = "network-participant-service";
    private static final String PARTICIPANT_ALIS_SERVICE_KEY = "participant-alias-service";

    // Cache names for different network participant operations
    public static final String PARTICIPANT_BY_INTTRA_COMPANY_ID_CACHE = "PARTICIPANT_BY_INTTRA_COMPANY_ID_CACHE";
    public static final String PARTICIPANT_BY_SCAC_CACHE = "PARTICIPANT_BY_SCAC_CACHE";
    public static final String PARTICIPANT_SUBMODULE_ENTITLEMENT_CACHE = "PARTICIPANT_SUBMODULE_ENTITLEMENT_CACHE";
    public static final String PARTICIPANT_BY_GLOBAL_ID = "PARTICIPANT_BY_GLOBAL_ID";
    public static final String PARTICIPANT_BY_ID_CACHE = "PARTICIPANT_BY_ID_CACHE";
    public static final String PARTICIPANT_ALIAS_BY_ALIAS_CACHE = "PARTICIPANT_ALIAS_BY_ALIAS_CACHE";
    public static final String PARTICIPANT_ALIAS_BY_ID_CACHE = "PARTICIPANT_ALIAS_BY_ID_CACHE";

    // URL path constants
    private static final String ALIASES = "aliases";

    // Service client and configuration dependencies
    private final ServiceClient client;
    // Pre-constructed URLs for optimized service calls
    private final String networkParticipantServiceUrl;
    private final String aliasNameUrl;
    private final String aliasUrl;

    /**
     * Constructor that initializes the service with required dependencies and configurations.
     * Sets up service definitions and constructs optimized URLs for various operations.
     *
     * @param networkServiceDefinition service definition for network participant operations
     * @param aliasServiceDefinition service definition for alias operations
     * @param client the service client for making HTTP requests
     */
    @Inject
    public NetworkParticipantServiceImpl(@Named(NETWORK_SERVICE_KEY) final ServiceDefinition networkServiceDefinition,
                                         @Named(PARTICIPANT_ALIS_SERVICE_KEY) final ServiceDefinition aliasServiceDefinition,
                                         final ServiceClient client) {
        this.client = client;
        // Ensure service URL ends with slash for proper URL construction
        this.networkParticipantServiceUrl = networkServiceDefinition.getPreppedUri();

        // Pre-construct alias service URLs for performance optimization
        aliasNameUrl = aliasServiceDefinition.getPreppedUri();
        aliasUrl = aliasServiceDefinition.getPreppedUri().replaceAll("aliases/" +  "$", "");
    }

    /**
     * {@inheritDoc}
     *
     * This implementation converts the query object to a parameter map and makes
     * a service call to retrieve matching participants. Returns empty list if
     * no participants are found or if the service call fails.
     */
    @Override
    public List<NetworkParticipant> getNetworkParticipants(NetworkParticipantQuery query) {
        // Convert query object to service parameters
        final MultivaluedHashMap<String, Object> params = new MultivaluedHashMap<>(query.toMap());

        // Call the centralized network participant service
        final Optional<List<NetworkParticipant>> participants = client.get(
                networkParticipantServiceUrl,
                params,
                new GenericType<List<NetworkParticipant>>() {
                });
        return participants.orElse(Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     *
     * This implementation uses the generic query method with INTTRA company ID filter
     * and ensures only a single result is returned. Results are cached locally
     * for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_BY_INTTRA_COMPANY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Optional<NetworkParticipant> getByInttraCompanyId(String inttraCompanyId) {
        // Build query with INTTRA company ID filter
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .inttraCompanyId(inttraCompanyId)
                .build();
        final List<NetworkParticipant> networkParticipants = getNetworkParticipants(query);
        return getSingleResult(networkParticipants);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation uses the generic query method with SCAC code filter
     * and ensures only a single result is returned. Results are cached locally
     * for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_BY_SCAC_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Optional<NetworkParticipant> getByScacCode(String scacCode) {
        // Build query with SCAC code filter
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .scacCode(scacCode)
                .build();
        final List<NetworkParticipant> networkParticipants = getNetworkParticipants(query);
        return getSingleResult(networkParticipants);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation constructs a dynamic URI with module type and query parameters
     * to retrieve submodule entitlements. The fromParent parameter controls whether
     * parent company entitlements are included in the results.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_SUBMODULE_ENTITLEMENT_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<SubModuleEntitlement> getCompanySubmoduleEntitlements(ModuleType moduleType, int companyId, boolean fromParent) {
        // Construct dynamic URI with module type and query parameters
        String URI = networkParticipantServiceUrl + moduleType.name() + "/submoduleentitlement?fromParent=" + fromParent + "&inttraCompanyId=" +companyId;
        final MultivaluedHashMap<String, Object> params = new MultivaluedHashMap<>();

        // Call the centralized submodule entitlement service
        final Optional<List<SubModuleEntitlement>> subModuleEntitlements = client.get(URI, params,  new GenericType<List<SubModuleEntitlement>>() { });
        return subModuleEntitlements.orElse(Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     *
     * This implementation uses the generic query method with global ID filter
     * and ensures only a single result is returned. Results are cached locally
     * for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_BY_GLOBAL_ID, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Optional<NetworkParticipant> getByGlobalId(String globalId) {
        // Build query with global ID filter
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .globalId(globalId)
                .build();
        final List<NetworkParticipant> networkParticipants = getNetworkParticipants(query);
        return getSingleResult(networkParticipants);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation makes a direct service call using the participant ID
     * appended to the service URL. Results are cached locally for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_BY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Optional<NetworkParticipant> getById(int id) {
        // Construct URL with participant ID and make direct service call
        String url = networkParticipantServiceUrl + id;
        return client.get(url,null, NetworkParticipant.class);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation retrieves aliases by name with owner ID parameter.
     * Results are cached locally for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_ALIAS_BY_ALIAS_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public List<Alias> getByAliasName(String aliasName, int aliasOwnerParticipantId) {
        // Prepare parameters with participant ID filter
        final MultivaluedHashMap<String, Object> params = new MultivaluedHashMap<>(1);
        params.putSingle("participantId", aliasOwnerParticipantId);

        // Call alias service with name and owner parameters
        return client.get(aliasNameUrl + aliasName, params, new GenericType<List<Alias>>(){}).orElse(Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     *
     * This implementation constructs a dynamic URI for participant-specific alias lookup.
     * Results are cached locally for performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = PARTICIPANT_ALIAS_BY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN, enableMetrics = true)
    public Alias getByParticipantId(int participantId, int aliasOwnerParticipantId) {
        // Prepare parameters with owner ID filter
        MultivaluedHashMap<String, Object> params = new MultivaluedHashMap<>(1);
        params.add("ownerId", aliasOwnerParticipantId);

        // Construct dynamic service URI for participant alias lookup
        String serviceUri = aliasUrl + participantId + "/" + ALIASES;
        return client.get(serviceUri, params, Alias.class).orElse(null);
    }

    /**
     * Private helper method that ensures only a single result is returned from participant queries.
     * This method handles the common pattern of expecting exactly one participant from a query.
     *
     * @param networkParticipants the list of participants from a query
     * @return Optional containing the single participant if found, empty if none, throws exception if multiple
     * @throws IllegalStateException if multiple participants are found when expecting only one
     */
    private Optional<NetworkParticipant> getSingleResult(List<NetworkParticipant> networkParticipants) {
        if (networkParticipants == null || networkParticipants.isEmpty()) {
            return Optional.empty();
        } else if (networkParticipants.size() == 1) {
            return Optional.ofNullable(networkParticipants.get(0));
        } else {
            throw new IllegalStateException("Found multiple NetworkParticipant objects");
        }
    }
}
