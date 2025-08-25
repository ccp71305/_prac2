package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Optional;

/**
 * Represents a custom location defined by a partner organization.
 * This model contains partner-specific location information and provides
 * conversion capabilities to standard Geography objects.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomLocation {
    private Integer id;
    private String unlocCode;
    private String standardName;
    private Integer countryReference;
    private String countryName;
    private String subdivisionName;

    public Geography getGeography() {
        return Geography.builder()
                .locationId(this.getId())
                .locationName(this.getStandardName())
                .subdivisionName(this.getSubdivisionName())
                .countryName(this.getCountryName())
                .unLocode(this.getUnlocCode())
                .build();
    }

}
