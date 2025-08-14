package com.inttra.mercury.networkservices.optionalvalidation;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.optionalvalidation.model.ModuleType;
import com.inttra.mercury.networkservices.optionalvalidation.model.OptionalValidation;
import java.util.List;

/**
 * Service interface for optional validation operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide optional validation rule retrieval functionality.
 *
 * The service supports operations for:
 * - Retrieving optional validation rules by module type and company ID
 * - Caching validation rules for performance optimization
 * - Dynamic rule filtering based on business context
 */
@ImplementedBy(OptionalValidationsServiceImpl.class)
public interface OptionalValidationsService {

    /**
     * Retrieves optional validation rules for a specific module type and company.
     * This method fetches validation rules that are applicable to the given module
     * and company context, providing customizable validation logic.
     *
     * @param moduleType the module type for which validation rules are requested
     * @param companyId the company identifier for context-specific rules (can be null for global rules)
     * @return List of OptionalValidation objects matching the criteria, empty list if none found
     */
    List<OptionalValidation> getOptionalValidations(ModuleType moduleType, String companyId);
}
