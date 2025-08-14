package com.inttra.mercury.networkservices.referencedata;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.referencedata.model.ContainerType;

import java.util.Optional;

/**
 * Service interface for container type reference data operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide container type reference data retrieval functionality.
 *
 * The service supports operations for:
 * - Container type lookup by type code
 * - Caching container type data for performance optimization
 * - Integration with centralized reference data services
 */
@ImplementedBy(ContainerTypeServiceImpl.class)
public interface ContainerTypeService {

    /**
     * Retrieves container type information by type code.
     * This method fetches container type details including dimensions, categories,
     * and specifications from the centralized reference data service.
     *
     * @param typeCode the container type code to search for
     * @return Optional containing the ContainerType if found, empty otherwise
     */
    Optional<ContainerType> getContainerType(String typeCode);
}
