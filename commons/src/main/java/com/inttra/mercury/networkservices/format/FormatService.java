package com.inttra.mercury.networkservices.format;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.format.model.Format;

/**
 * Service interface for retrieving format information from centralized internal NetworkServices.
 *
 * This service provides functionality to fetch format details by ID from the centralized
 * NetworkServices. It acts as a client interface for format-related operations within
 * the Mercury ecosystem.
 *
 * @author Mercury Services Team
 * @since 1.0
 */
@ImplementedBy(FormatServiceImpl.class)
public interface FormatService {

    /**
     * Retrieves format information by the specified ID.
     *
     * This method fetches format details from the NetworkServices using the provided ID.
     * The implementation includes caching for performance optimization.
     *
     * @param id The unique identifier of the format to retrieve. Must not be null or empty.
     * @return Format object containing the format details, or null if no format is found with the given ID
     * @throws IllegalArgumentException if the provided ID is null or empty
     * @throws RuntimeException if there's an error communicating with the NetworkServices
     */
    Format getFormat(String id);
}
