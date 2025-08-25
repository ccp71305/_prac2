package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a geographical location with its associated location details.
 * This model contains location information including unique identifiers,
 * names, and country-specific data used across the Mercury platform.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Geography {
    private Integer locationId;
    private String locationName;
    private String countryName;
    private String unLocode;
    private String countryCode;
    private String subdivisionName;
}
