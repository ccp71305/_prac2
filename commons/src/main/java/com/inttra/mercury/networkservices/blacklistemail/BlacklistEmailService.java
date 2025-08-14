package com.inttra.mercury.networkservices.blacklistemail;

import com.google.inject.ImplementedBy;

import java.util.Collection;
import java.util.Set;

/**
 * Service interface for validating email addresses against a blacklist.
 *
 * This service provides functionality to validate a collection of email addresses
 * against a centralized blacklist service and returns only the clean email addresses
 * that are NOT found in the blacklist.
 *
 * @author Mercury Services Team
 * @since 1.0
 */
@ImplementedBy(BlacklistEmailServiceImpl.class)
public interface BlacklistEmailService {

    /**
     * Validates a collection of email addresses against the blacklist service.
     *
     * This method takes a collection of email addresses and checks them against
     * a centralized blacklist service. It returns a set containing only those
     * email addresses that are NOT found in the blacklist (clean emails).
     *
     * @param sourceEmailAddressList Collection of email addresses to validate.
     *                              Can be null or empty, in which case an empty set is returned.
     * @return Set of clean (non-blacklisted) email addresses from the input collection.
     *         Returns an empty set if all addresses are blacklisted,
     *         or if the input collection is null/empty.
     * @throws RuntimeException if there's a critical error in validation process
     */
    public Set<String> validate(Collection<String> sourceEmailAddressList);
}
