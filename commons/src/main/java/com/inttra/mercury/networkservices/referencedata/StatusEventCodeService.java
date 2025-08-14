package com.inttra.mercury.networkservices.referencedata;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.referencedata.model.StatusEventCode;

import java.util.Optional;
import java.util.Set;

/**
 * Service interface for status event code reference data operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide status event code reference data retrieval functionality.
 *
 * The service supports operations for:
 * - Individual status event code lookup by event code
 * - Bulk retrieval of all available status event codes
 * - Caching status event code data for performance optimization
 */
@ImplementedBy(StatusEventCodeServiceImpl.class)
public interface StatusEventCodeService {

    /**
     * Retrieves status event code information by event code.
     * This method fetches detailed status event code information including
     * description, classifier, and metadata from the centralized reference data service.
     *
     * @param eventCode the event code to search for
     * @return Optional containing the StatusEventCode if found, empty otherwise
     */
    Optional<StatusEventCode> getStatusEventCode(String eventCode);

    /**
     * Retrieves all available status event codes from the reference data service.
     * This method returns a set of all event code strings for validation and
     * enumeration purposes across the Mercury platform.
     *
     * @return Set of all available status event code strings, empty set if none found
     */
    Set<String> getAllStatusEventCodes();
}
