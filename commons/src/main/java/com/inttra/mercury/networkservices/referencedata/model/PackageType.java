package com.inttra.mercury.networkservices.referencedata.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Package Type reference data model representing standardized packaging specifications
 * used in shipping and logistics operations. Contains mapping between different
 * industry standard codes (EDIFACT, X12, XML) and package type definitions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PackageType {

    private int id;

    private String standardName;

    private String shortName;

    private String description;

    private String edifactCode;

    private String x12Code;

    private String xmlCode;

    private Status statusCode;

    private Date lastModifiedDateUtc;

    private String lastModifiedBy;

}
