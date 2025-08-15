package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a country entity with its standard name and associated identifiers.
 * This model contains country-specific information including various country
 * identification codes and standards used in geographic operations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public class Country {
	private Integer id;
	private String standardName;

	@Builder.Default
	private List<CountryIdentifier> identifiers = new ArrayList<CountryIdentifier>();
	private String status;
}
