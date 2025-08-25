package com.inttra.mercury.networkservices.geography;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.geography.model.Alias;
import com.inttra.mercury.networkservices.geography.model.CustomLocation;
import com.inttra.mercury.networkservices.geography.model.Geography;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Optional;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_60_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of GeographyService that provides geography-related operations
 * by interfacing with the centralized NetworkServices.
 *
 * This client implementation handles:
 * - Geography data retrieval with local caching for performance optimization
 * - Partner-specific custom location management
 * - Alias operations for geographic entities
 * - Service endpoint configuration and URL construction
 *
 * The implementation uses local caching to improve performance and reduce
 * network calls to the centralized services. All cache configurations use
 * 60-minute expiration with configurable maximum cache sizes.
 */
@Slf4j
@Singleton
public class GeographyServiceImpl implements GeographyService {

    // Cache names for different geography operations
    public static final String GEOGRAPHY_BY_LOCATION_CODE_CACHE = "GEOGRAPHY_BY_LOCATION_CODE_CACHE";
    public static final String GEOGRAPHY_BY_ID_CACHE = "GEOGRAPHY_BY_ID_CACHE";
    public static final String CUSTOM_GEOGRAPHY_BY_UNLOC = "CUSTOM_GEOGRAPHY_BY_UNLOC";
    public static final String GEO_ALIAS_BY_ALIAS_CACHE = "GEO_ALIAS_BY_ALIAS_CACHE";
    public static final String GEO_ALIAS_BY_ID_CACHE = "GEO_ALIAS_BY_ID_CACHE";

    // Service keys for different NetworkService endpoints
    private final String PARTNER_LOCATION_SERVICE_KEY = "geography-partnerlocation-service";
    private static final String GEO_ALIAS_SERVICE_KEY = "geography-alias-service";
    private static final String GEO_SERVICE_KEY = "geography-service";

    // Service client and configuration dependencies
    private final ServiceClient client;
    private final ServiceDefinition geoDefinition;
    private final ServiceDefinition partnerCustomLocationDefination;

    // Pre-constructed URLs for optimized service calls
    private final String searchByIdURL;
    private final String aliasByNameUrl;
    private final String aliasByIdUrl;

    /**
     * Constructor that initializes the service with required dependencies and configurations.
     * Sets up service definitions and constructs optimized URLs for various operations.
     *
     * @param geoDefinition service definition for geography operations
     * @param partnerCustomLocationDefination service definition for partner custom locations
     * @param geoAliasDefinition service definition for alias operations
     * @param client the service client for making HTTP requests
     */
    @Inject
    public GeographyServiceImpl(@Named(GEO_SERVICE_KEY) ServiceDefinition geoDefinition,
                                @Named(PARTNER_LOCATION_SERVICE_KEY) ServiceDefinition partnerCustomLocationDefination,
                                @Named(GEO_ALIAS_SERVICE_KEY) ServiceDefinition geoAliasDefinition,
                                ServiceClient client) {
        this.client = client;
        this.geoDefinition = geoDefinition;
        this.partnerCustomLocationDefination = partnerCustomLocationDefination;

        // Pre-construct URLs for performance optimization
        this.searchByIdURL = geoDefinition.getPreppedUri() + "search/";

        // Configure alias service URLs - assumes URL ends with /aliases
        aliasByNameUrl = geoAliasDefinition.getPreppedUri();
        aliasByIdUrl = geoAliasDefinition.getPreppedUri().replaceAll("aliases/" +  "$", "");
    }

    /**
     * {@inheritDoc}
     *
     * This implementation fetches geography data from the centralized service
     * and returns the first matching result. Results are cached locally for
     * performance optimization.
     */
    @Override
    @WithLocalCache(cacheName = GEOGRAPHY_BY_LOCATION_CODE_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN, enableMetrics = true)
    public Optional<Geography> getByLocationCode(String code) {
        // Call the centralized geography service to get location data
        final Optional<List<Geography>> geography = client.get(geoDefinition.getPreppedUri() + code, null, new GenericType<List<Geography>>(){});

        // Return the first result if available, empty otherwise
        return geography.flatMap(l -> (l.isEmpty() || l.get(0) == null) ? Optional.empty() : Optional.of(l.get(0)));
    }

    /**
     * {@inheritDoc}
     *
     * This implementation directly fetches geography data by ID from the
     * centralized service with local caching enabled.
     */
    @Override
    @WithLocalCache(cacheName = GEOGRAPHY_BY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN, enableMetrics = true)
    public Optional<Geography> getById(Integer id) {
        // Direct service call to fetch geography by unique identifier
        return client.get(searchByIdURL + id, null, new GenericType<Geography>(){});
    }

    /**
     * {@inheritDoc}
     *
     * This implementation fetches partner-specific custom location data
     * and converts it to a standard Geography object. The conversion is
     * handled by the CustomLocation model's getGeography() method.
     */
    @Override
    @WithLocalCache(cacheName = CUSTOM_GEOGRAPHY_BY_UNLOC, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN, enableMetrics = true)
    public Optional<Geography> getPartnerCustomGeography(String inttraCompanyId, String unlocCode) {
        // Prepare query parameters for partner custom location lookup
        final MultivaluedHashMap<String, String> params = new MultivaluedHashMap<>();
        params.add("inttracompanyid", inttraCompanyId);
        params.add("unloccode", unlocCode);

        // Fetch custom location and convert to standard Geography format
        Optional<CustomLocation> customLocation = client.get(partnerCustomLocationDefination.getPreppedUri(), params, CustomLocation.class);
        return customLocation.map(CustomLocation::getGeography);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation validates input parameters and fetches alias data
     * from the centralized service using the alias name and owner identifier.
     */
    @WithLocalCache(cacheName = GEO_ALIAS_BY_ALIAS_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN, enableMetrics = true)
    public Optional<Alias> getByAliasAndOwnerId(String alias, Integer ownerId) {
        // Validate required parameters before making service call
        if (StringUtils.isBlank(alias) || ownerId == null) {
            return Optional.empty();
        }

        // Prepare query parameters for alias lookup
        final MultivaluedHashMap<String, Integer> params = new MultivaluedHashMap<>(1);
        params.putSingle("participantId", ownerId);

        // Fetch alias data from centralized service
        return client.get(aliasByNameUrl + alias, params, Alias.class);
    }

    /**
     * {@inheritDoc}
     *
     * This implementation validates input parameters and constructs the
     * appropriate service URL for fetching aliases by location and owner.
     */
    @WithLocalCache(cacheName = GEO_ALIAS_BY_ID_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_60_MIN, enableMetrics = true)
    public Optional<Alias> getByLocationIdAndOwnerId(Integer locationId, Integer ownerId) {
        // Validate required parameters before making service call
        if (locationId == null || ownerId == null) {
            return Optional.empty();
        }

        // Prepare query parameters for location-based alias lookup
        final MultivaluedHashMap<String, Integer> params = new MultivaluedHashMap<>();
        params.putSingle("ownerId", ownerId);

        // Construct service URL with location ID and fetch alias data
        String serviceUri = aliasByIdUrl + locationId + "/aliases" ;
        return client.get(serviceUri, params, Alias.class);
    }
}
