package com.inttra.mercury.networkservices.referencedata;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.cache.local.WithLocalCache;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.referencedata.model.ContainerType;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Optional;

import static com.inttra.mercury.networkservices.Constants.CACHE_ITEM_EXPIRES_30_MIN;
import static com.inttra.mercury.networkservices.Constants.DEFAULT_MAX_CACHE_ITEMS_SIZE;

/**
 * Implementation of ContainerTypeService that provides container type reference data operations.
 * This client implementation communicates with the centralized NetworkServices to retrieve
 * container type information with caching support for performance optimization.
 *
 * Features:
 * - Local caching with 30-minute expiration
 * - Input validation for type codes
 * - Integration with centralized reference data services
 * - Singleton pattern for efficient resource usage
 */
@Slf4j
@Singleton
public class ContainerTypeServiceImpl implements ContainerTypeService {

	private static final String CONTAINER_TYPE_SERVICE_KEY = "reference-data-containertype-service";
	public static final String CONTAINER_TYPE_BY_TYPE_CODE_CACHE = "CONTAINER_TYPE_BY_TYPE_CODE_CACHE";

	private final ServiceClient client;
	private final ServiceDefinition containerTypeDefinition;

	/**
	 * Constructor for dependency injection of required service components.
	 *
	 * @param containerTypeDefinition service definition for container type endpoints
	 * @param client HTTP service client for making requests to NetworkServices
	 */
	@Inject
	public ContainerTypeServiceImpl(@Named(CONTAINER_TYPE_SERVICE_KEY) final ServiceDefinition containerTypeDefinition, final ServiceClient client) {
		this.client = client;
		this.containerTypeDefinition = containerTypeDefinition;
	}

	/**
	 * Retrieves container type information by type code with local caching.
	 * Validates input parameter and makes HTTP request to centralized service.
	 *
	 * @param typeCode the container type code to lookup
	 * @return Optional containing ContainerType if found, empty if not found or invalid input
	 */
	@Override
	@WithLocalCache(cacheName = CONTAINER_TYPE_BY_TYPE_CODE_CACHE, maximumSize = DEFAULT_MAX_CACHE_ITEMS_SIZE, expireAfterWriteInMinutes = CACHE_ITEM_EXPIRES_30_MIN)
	public Optional<ContainerType> getContainerType(String typeCode){
		// Validate input parameter before making service call
		if (StringUtils.isBlank(typeCode)) {
			log.debug("Container type code is blank or null, returning empty result");
			return Optional.empty();
		}

		// Prepare query parameters for the service request
		final MultivaluedHashMap<String, String> params = new MultivaluedHashMap<>();
		params.add("typeCode",typeCode);

		// Make HTTP GET request to the centralized reference data service
		log.debug("Fetching container type for typeCode: {}", typeCode);
		Optional<List<ContainerType>> containerTypeList = client.get(containerTypeDefinition.getPreppedUri(),params,new GenericType<List<ContainerType>>(){});

		// Extract first result from the list response, handling empty or null results
		return containerTypeList.flatMap(ctl -> {
			if (ctl.isEmpty() || ctl.get(0) == null) {
				log.debug("No container type found for typeCode: {}", typeCode);
				return Optional.empty();
			}
			log.debug("Found container type for typeCode: {}", typeCode);
			return Optional.of(ctl.get(0));
		});
	}
}
