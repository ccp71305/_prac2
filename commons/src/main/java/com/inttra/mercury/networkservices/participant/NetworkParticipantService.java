package com.inttra.mercury.networkservices.participant;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.participant.model.Alias;
import com.inttra.mercury.networkservices.participant.model.ModuleType;
import com.inttra.mercury.networkservices.participant.model.NetworkParticipant;
import com.inttra.mercury.networkservices.participant.model.SubModuleEntitlement;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for network participant operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide participant data retrieval and alias management functionality.
 *
 * The service supports operations for:
 * - Network participant retrieval by various identifiers
 * - Participant alias management and lookup
 * - Submodule entitlement queries
 * - Caching participant data for performance optimization
 */
@ImplementedBy(NetworkParticipantServiceImpl.class)
public interface NetworkParticipantService {

    /**
     * Retrieves network participants based on the provided query criteria.
     * This method supports flexible querying with multiple filter parameters.
     *
     * @param query the query object containing filter criteria
     * @return List of NetworkParticipant objects matching the criteria, empty list if none found
     */
    List<NetworkParticipant> getNetworkParticipants(NetworkParticipantQuery query);

    /**
     * Retrieves a network participant by INTTRA company identifier.
     * This method includes local caching for performance optimization.
     *
     * @param inttraCompanyId the INTTRA company identifier
     * @return Optional containing the NetworkParticipant if found, empty otherwise
     */
    Optional<NetworkParticipant> getByInttraCompanyId(String inttraCompanyId);

    /**
     * Retrieves a network participant by global identifier.
     * This method includes local caching for performance optimization.
     *
     * @param globalId the global identifier for the participant
     * @return Optional containing the NetworkParticipant if found, empty otherwise
     */
    Optional<NetworkParticipant> getByGlobalId(String globalId);

    /**
     * Retrieves a network participant by unique identifier.
     * This method includes local caching for performance optimization.
     *
     * @param id the unique identifier for the participant
     * @return Optional containing the NetworkParticipant if found, empty otherwise
     */
    Optional<NetworkParticipant> getById(int id);

    /**
     * Retrieves a network participant by SCAC (Standard Carrier Alpha Code).
     * This method includes local caching for performance optimization.
     *
     * @param scacCode the SCAC code for the participant
     * @return Optional containing the NetworkParticipant if found, empty otherwise
     */
    Optional<NetworkParticipant> getByScacCode(String scacCode);

    /**
     * Retrieves submodule entitlements for a specific company and module type.
     * This method supports parent hierarchy lookup for inherited entitlements.
     *
     * @param moduleType the module type for which entitlements are requested
     * @param companyId the company identifier
     * @param fromParent whether to include entitlements from parent companies
     * @return List of SubModuleEntitlement objects, empty list if none found
     */
    List<SubModuleEntitlement> getCompanySubmoduleEntitlements(ModuleType moduleType, int companyId, boolean fromParent);

    /**
     * Retrieves participant aliases by alias name and owner identifier.
     * This method includes local caching for performance optimization.
     *
     * @param aliasName the alias name to search for
     * @param aliasOwnerId the identifier of the entity that owns this alias
     * @return List of Alias objects matching the criteria, empty list if none found
     */
    List<Alias> getByAliasName(String aliasName, int aliasOwnerId);

    /**
     * Retrieves a participant alias by participant ID and alias owner identifier.
     * This method includes local caching for performance optimization.
     *
     * @param participantId the identifier of the participant
     * @param aliasOwnerId the identifier of the entity that owns this alias
     * @return Alias if found, null otherwise
     */
    Alias getByParticipantId(int participantId, int aliasOwnerId);
}
