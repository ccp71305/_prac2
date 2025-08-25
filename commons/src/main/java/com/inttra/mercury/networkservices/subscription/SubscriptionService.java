package com.inttra.mercury.networkservices.subscription;

import com.google.inject.ImplementedBy;
import com.inttra.mercury.networkservices.subscription.model.ModuleType;
import com.inttra.mercury.networkservices.subscription.model.Subscription;

import java.util.List;

/**
 * Service interface for subscription management operations in the Mercury platform.
 * This service acts as a client implementation that interfaces with the centralized
 * NetworkServices to provide subscription data retrieval functionality.
 *
 * The service supports operations for:
 * - Retrieving subscriptions by company ID for specific modules
 * - Bulk retrieval of subscriptions by module type
 * - Individual subscription lookup by hash key
 * - Subscription retrieval by EDI ID for specific modules
 * - Caching subscription data for performance optimization
 */
@ImplementedBy(SubscriptionServiceImpl.class)
public interface SubscriptionService {

    /**
     * Retrieves subscriptions by company ID for a specific module type.
     * This method fetches subscription configurations associated with a particular
     * company and module from the centralized subscription service.
     *
     * @param moduleType the module type to filter subscriptions
     * @param inttraCompanyId the INTTRA company ID to search for
     * @return List of subscriptions matching the criteria, empty list if none found
     */
    List<Subscription> getSubscriptionsByCompanyId(ModuleType moduleType, String inttraCompanyId);

    /**
     * Retrieves all subscriptions for a specific module type.
     * This method returns all subscription configurations for the specified
     * module across the Mercury platform.
     *
     * @param moduleType the module type to retrieve subscriptions for
     * @return List of all subscriptions for the module type, empty list if none found
     */
    List<Subscription> getSubscriptions(ModuleType moduleType);

    /**
     * Retrieves a specific subscription by its unique hash key.
     * This method provides direct access to subscription details using
     * the subscription's unique hash identifier.
     *
     * @param hashKey the unique hash key identifier for the subscription
     * @return Subscription object if found, null otherwise
     */
    Subscription findByHashKey(String hashKey);

    /**
     * Retrieves subscriptions by EDI ID for a specific module type.
     * This method fetches subscription configurations associated with a particular
     * EDI identifier and module from the centralized subscription service.
     *
     * @param moduleType the module type to filter subscriptions
     * @param ediId the EDI ID to search for
     * @return List of subscriptions matching the criteria, empty list if none found
     */
    List<Subscription> getSubscriptionsByEdiId(ModuleType moduleType, String ediId);
}
