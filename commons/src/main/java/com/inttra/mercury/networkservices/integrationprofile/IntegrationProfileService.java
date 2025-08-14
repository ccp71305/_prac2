package com.inttra.mercury.networkservices.integrationprofile;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.integrationprofile.model.IntegrationProfile;

import java.util.List;

/**
 * Service interface for integration profile operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide integration profile data retrieval functionality.
 *
 * The service supports operations for:
 * - Retrieving individual integration profiles by ID
 * - Fetching all available integration profiles
 * - Caching integration profile data for performance optimization
 */
@ImplementedBy(IntegrationProfileServiceImpl.class)
public interface IntegrationProfileService {

    /**
     * Retrieves a specific integration profile by its unique identifier.
     *
     * @param id the unique identifier for the integration profile
     * @return IntegrationProfile if found, null otherwise
     */
    IntegrationProfile getIntegrationProfile(String id);

    /**
     * Retrieves all available integration profiles from the centralized service.
     *
     * @return List of IntegrationProfile objects, empty list if none found
     */
    List<IntegrationProfile> getIntegrationProfiles();
}
