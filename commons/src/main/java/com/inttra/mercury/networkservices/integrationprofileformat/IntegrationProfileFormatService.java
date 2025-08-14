package com.inttra.mercury.networkservices.integrationprofileformat;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormat;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormatRequestParams;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for integration profile format operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide integration profile format data retrieval functionality.
 *
 * The service supports operations for:
 * - Retrieving integration profile formats with filtering parameters
 * - Fetching individual profile formats by ID
 * - Default value management for format attributes
 * - Caching integration profile format data for performance optimization
 */
@ImplementedBy(IntegrationProfileFormatServiceImpl.class)
public interface IntegrationProfileFormatService {

    /**
     * Retrieves integration profile formats based on the provided filter parameters.
     * This method supports filtering by integration profile ID, format type, envelope version, and active status.
     *
     * @param params the filter parameters for querying integration profile formats
     * @return List of IntegrationProfileFormat objects matching the criteria, empty list if none found
     */
    List<IntegrationProfileFormat> getIntegrationProfileFormat(IntegrationProfileFormatRequestParams params);

    /**
     * Retrieves a specific integration profile format by its unique identifier.
     * This method includes default value processing for missing format attributes.
     *
     * @param id the unique identifier for the integration profile format
     * @return IntegrationProfileFormat if found, null otherwise
     */
    IntegrationProfileFormat getIntegrationProfileFormat(String id);
}
