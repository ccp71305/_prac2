package com.inttra.mercury.networkservices.integrationprofile.model;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;

/**
 * Represents an integration profile configuration for network participants.
 * This model contains participant-specific integration settings including protocol
 * information, attributes, and helper methods for retrieving specific identifiers
 * used across the Mercury platform for various integration protocols.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class IntegrationProfile {
    private int integrationProfileId;
    private int networkParticipantId;
    private String name;
    private String integrationProtocolCode;
    private List<IntegrationProfileAttribute> integrationProfileAttributes;
    private String status;
    private String createdBy;
    private String createdDateUtc;
    private String lastModifiedBy;
    private String lastModifiedByDateUtc;

    @JsonIgnore
    public String getEDIId() {
        if(this.integrationProfileAttributes != null) {
            return this.integrationProfileAttributes.stream()
                    .filter(Objects::nonNull)
                    .filter(ipAtt -> "ediId".equalsIgnoreCase(ipAtt.getCode()))
                    .map(IntegrationProfileAttribute::getValue)
                    .filter(Objects::nonNull)
                    .findFirst().orElse("");
        }
        return "";
    }

    @JsonIgnore
    public String getMFTId() {
        if(this.integrationProfileAttributes != null) {
            return this.integrationProfileAttributes.stream()
                    .filter(Objects::nonNull)
                    .filter(ipAtt -> "mftId".equalsIgnoreCase(ipAtt.getCode()))
                    .map(IntegrationProfileAttribute::getValue)
                    .filter(Objects::nonNull)
                    .findFirst().orElse("");
        }
        return "";
    }

}
