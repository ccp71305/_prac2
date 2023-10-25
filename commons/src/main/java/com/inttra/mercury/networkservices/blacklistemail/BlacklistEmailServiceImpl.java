package com.inttra.mercury.networkservices.blacklistemail;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.core.GenericType;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Common implementation for BlacklistEmailService.
 * Can be used by all modules.
 */
@Slf4j
@Singleton
public class BlacklistEmailServiceImpl implements BlacklistEmailService {
    private final String NETWORK_SERVICE_KEY = "blacklist-email";

    private final ServiceClient client;
    private final ServiceDefinition serviceDefinition;
    private final String validateUrl;

    @Inject
    public BlacklistEmailServiceImpl(@Named(NETWORK_SERVICE_KEY) final ServiceDefinition serviceDefinition,
                                 final ServiceClient client) {
        this.client = client;
        this.serviceDefinition = serviceDefinition;
        this.validateUrl = serviceDefinition.getUri() + "/validate";
    }

    @Override
    public Set<String> validate(Collection<String> sourceEmailAddressList) {
        if(sourceEmailAddressList == null || sourceEmailAddressList.isEmpty()) {
            return new HashSet<>();
        }
        try {
            String payLoad = JsonSupport.toJsonString(sourceEmailAddressList);
            log.info("Payload: {}", payLoad);
            return client.post(validateUrl, payLoad, new GenericType<Set<String>>(){});
        } catch (Exception ex) { // in case of any exceptions return the source list.
            return new HashSet<>(sourceEmailAddressList);
        }
    }
}
