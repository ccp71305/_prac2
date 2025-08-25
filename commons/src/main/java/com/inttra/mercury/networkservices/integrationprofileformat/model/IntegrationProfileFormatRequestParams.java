package com.inttra.mercury.networkservices.integrationprofileformat.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents request parameters for retrieving integration profile format data.
 * This model contains filter criteria used to query integration profile formats
 * from the centralized NetworkServices with various search parameters.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IntegrationProfileFormatRequestParams {
    private Integer integrationProfileId;
    private String format;
    private String envelopeVersion;
    private boolean active;
}
