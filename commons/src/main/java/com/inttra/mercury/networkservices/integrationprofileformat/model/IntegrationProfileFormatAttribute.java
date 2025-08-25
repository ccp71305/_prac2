package com.inttra.mercury.networkservices.integrationprofileformat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents an attribute configuration for integration profile formats.
 * This model contains attribute-specific information including codes, values,
 * and metadata used in format-specific configurations across the Mercury platform.
 * Includes predefined attribute types for common format settings.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class IntegrationProfileFormatAttribute {
    public enum ATTRIBUTES {
        receiverEDIId,
        transactionsPerFile,
        timeLimitInMinutes,
    }
    private Integer integrationProfileFormatAttributeId;
    private String code;
    private String value;
    private String createdBy;
    private String createdDateUtc;
    private String lastModifiedBy;
    private String lastModifiedByDateUtc;
}
