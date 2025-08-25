package com.inttra.mercury.networkservices.integrationprofile.model;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents an attribute configuration for integration profiles.
 * This model contains attribute-specific information including codes, values,
 * and metadata used in integration profile configurations across the Mercury platform.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class IntegrationProfileAttribute {
    private int integrationProfileAttributeId;
    private String code;
    private String value;
    private String createdBy;
    private String createdDateUtc;
    private String lastModifiedBy;
    private String lastModifiedByDateUtc;
}
