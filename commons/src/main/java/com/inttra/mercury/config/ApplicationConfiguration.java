package com.inttra.mercury.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.core.Configuration;
import io.dropwizard.client.JerseyClientConfiguration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * ApplicationConfiguration for dropwizard yml
 */
public class ApplicationConfiguration extends Configuration {

    @Valid
    @NotNull
    private JerseyClientConfiguration jerseyClient = new JerseyClientConfiguration();

    @Valid
    @NotNull
    @JsonProperty("securityResources")
    private SecurityResources securityResources;

    private List<PartnerDetail> partnerDetails;

    @Valid
    @JsonProperty
    private List<ServiceDefinition> serviceDefinitions;

    @JsonProperty("jerseyClient")
    public JerseyClientConfiguration getJerseyClientConfiguration() {
        return jerseyClient;
    }

    public void setJerseyClient(JerseyClientConfiguration jerseyClient) {
        this.jerseyClient = jerseyClient;
    }

    @JsonProperty("securityResources")
    public SecurityResources getSecurityResources() {
        return securityResources;
    }

    public void setSecurityResources(SecurityResources securityResources) {
        this.securityResources = securityResources;
    }

    public List<ServiceDefinition> getServiceDefinitions() {
        return serviceDefinitions;
    }

    public void setServiceDefinitions(final List<ServiceDefinition> serviceDefinitions) {
        this.serviceDefinitions = serviceDefinitions;
    }

    private MailConfig mailConfig;

    public MailConfig getMailConfig() {
        return mailConfig;
    }

    public void setMailConfig(MailConfig mailConfig) {
        this.mailConfig = mailConfig;
    }

    public List<PartnerDetail> getPartnerDetails() {
        return partnerDetails;
    }

    public void setPartnerDetails(List<PartnerDetail> partnerDetails) {
        this.partnerDetails = partnerDetails;
    }
}
