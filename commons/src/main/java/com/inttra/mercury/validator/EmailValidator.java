package com.inttra.mercury.validator;

import com.inttra.mercury.util.ResourceHelper;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
public class EmailValidator {
    private static final String EMAIL_DOMAIN_BLACKLIST_FILE = "email-domain-blacklist/disposable-email-provider-domains";

    private List<String> blacklistDomains = new ArrayList<>();

    public EmailValidator() {
        log.info("EmailValidator loading " + EMAIL_DOMAIN_BLACKLIST_FILE);
        try {
            String blackListDomainsAsString = ResourceHelper.getResourceAsString(EMAIL_DOMAIN_BLACKLIST_FILE);
            if (blackListDomainsAsString.isEmpty()) {
                throw new Exception("Error: " + EMAIL_DOMAIN_BLACKLIST_FILE + " has no data!");
            }
            blacklistDomains = Arrays.asList(blackListDomainsAsString.split("[\\r\\n]+"));
            log.info("EmailValidator loaded " + EMAIL_DOMAIN_BLACKLIST_FILE);
        } catch (Exception e) {
            log.error("EmailValidator::EmailValidator() error with loading " + EMAIL_DOMAIN_BLACKLIST_FILE, e);
        }
    }

    /**
     * Validate email is not apart of blacklist domains
     *
     * @param email
     *            email for validation
     * @return true email domain not on blacklist, false email domain on blacklist
     */
    public boolean validate(final String email) {
        if (!email.contains("@")) {
            return false;
        }

        String domain = email.substring(email.indexOf("@") + 1).trim().toLowerCase();

        return !blacklistDomains.contains(domain);
    }
}
