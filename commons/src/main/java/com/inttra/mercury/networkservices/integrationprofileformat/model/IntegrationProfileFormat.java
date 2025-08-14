package com.inttra.mercury.networkservices.integrationprofileformat.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents an integration profile format configuration for data exchange.
 * This model contains format-specific settings including format details, transformation rules,
 * and attribute configurations. Provides helper methods for retrieving specific format
 * attributes and handles default value management for integration operations.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class IntegrationProfileFormat {
    private int integrationProfileFormatId;
    private Integer integrationProfileId;
    private int formatId;
    private String formatCode;
    private String format;
    private String archiveFormatType;
    private String envelopeVersion;
    private String directionCode;
    private String transformer;
    private Boolean active;
    private List<IntegrationProfileFormatAttribute> integrationProfileFormatAttributes;
    private String createdBy;
    private String createdDateUtc;
    private String lastModifiedBy;
    private String lastModifiedByDateUtc;

    @JsonIgnore
    public String getReceiverEdiId() {
        return getAttribute(IntegrationProfileFormatAttribute.ATTRIBUTES.receiverEDIId.name());
    }

    @JsonIgnore
    public Integer getTransactionsPerFile() {
        return getIntegerAttribute(IntegrationProfileFormatAttribute.ATTRIBUTES.transactionsPerFile.name());
    }

    @JsonIgnore
    public Integer getTimeLimitInMinutes() {
        return getIntegerAttribute(IntegrationProfileFormatAttribute.ATTRIBUTES.timeLimitInMinutes.name());
    }

    @JsonIgnore
    private Integer getIntegerAttribute(String attributeCode) {
        String value = getAttribute(attributeCode);
        try {
            return (value == null)
                    ? null
                    : Integer.parseInt(value);
        } catch (Exception e) {
            return null;
        }
    }

    @JsonIgnore
    private String getAttribute(String attributeCode) {
      return   (integrationProfileFormatAttributes == null || integrationProfileFormatAttributes.isEmpty())
                ? null
                : integrationProfileFormatAttributes
                .stream()
                .filter(attribute -> attributeCode.equalsIgnoreCase(attribute.getCode()) && !Strings.isNullOrEmpty(attribute.getValue()))
                .map(IntegrationProfileFormatAttribute::getValue)
                .findFirst()
                .orElse(null);
    }
}
