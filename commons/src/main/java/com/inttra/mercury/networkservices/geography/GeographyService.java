package com.inttra.mercury.networkservices.geography;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.geography.model.Alias;
import com.inttra.mercury.networkservices.geography.model.Geography;

import java.util.Optional;

/**
 * Service interface for geography-related operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide geography data retrieval and alias management functionality.
 *
 * The service supports operations for:
 * - Geography location lookup by various identifiers
 * - Partner-specific custom geography retrieval
 * - Alias management for geographic entities
 */
@ImplementedBy(GeographyServiceImpl.class)
public interface GeographyService {

    /**
     * Retrieves geography information by location code.
     *
     * @param code the location code to search for
     * @return Optional containing the Geography if found, empty otherwise
     */
    Optional<Geography> getByLocationCode(String code);

    /**
     * Retrieves partner-specific custom geography information.
     * This method fetches custom location data defined by a specific partner organization.
     *
     * @param inttraCompanyId the INTTRA company identifier
     * @param unlocCode the UN/LOCODE for the location
     * @return Optional containing the Geography if found, empty otherwise
     */
    Optional<Geography> getPartnerCustomGeography(String inttraCompanyId, String unlocCode);

    /**
     * Retrieves geography information by unique identifier.
     *
     * @param id the unique identifier for the geography record
     * @return Optional containing the Geography if found, empty otherwise
     */
    Optional<Geography> getById(Integer id);

    /**
     * Retrieves an alias by its name and owner identifier.
     * This method finds aliases that belong to a specific owner entity.
     *
     * @param alias the alias name to search for
     * @param ownerId the identifier of the entity that owns this alias
     * @return Optional containing the Alias if found, empty otherwise
     */
    public Optional<Alias> getByAliasAndOwnerId(String alias, Integer ownerId);

    /**
     * Retrieves an alias by location identifier and owner identifier.
     * This method finds aliases associated with a specific location and owned by a specific entity.
     *
     * @param locationId the identifier of the location
     * @param ownerId the identifier of the entity that owns this alias
     * @return Optional containing the Alias if found, empty otherwise
     */
    public Optional<Alias> getByLocationIdAndOwnerId(Integer locationId, Integer ownerId);
}
