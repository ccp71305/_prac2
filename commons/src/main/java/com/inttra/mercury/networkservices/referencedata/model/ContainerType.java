package com.inttra.mercury.networkservices.referencedata.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Container Type reference data model representing standardized shipping container specifications.
 * This model contains comprehensive information about container types including dimensions,
 * categories, and operational characteristics used throughout the Mercury platform.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContainerType {
	
	public static final String TYPE_CATEGORY_REEFER = "Reefer";
	
	public static final String TYPE_CATEGORY_HYBRID = "Hybrid";
	
	public static final String TYPE_CATEGORY_NOT_CONTROLLED = "Not Controlled";

    private int id;

    private String typeCode;

    private String groupCode;

    private String typeCategory;

    private String description;

    private String shortDescription;

    private boolean oogFlag;

    private String listHeight;

    private Double height;

    private String listLength;

    private Double length;

    private String listWidth;

    private Double width;

    private boolean spareIndicator;

    private String nonStandardType;

    private boolean displayFlag;

    private String displayCategory;

    private Status statusCode;

    private double teu;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastModifiedDateUtc;

    private String lastModifiedBy;
}
