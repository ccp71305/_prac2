package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a country identifier with its value and type.
 * This model contains country identification information using various
 * international standards like ISO codes.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public class CountryIdentifier {
	private Integer id;
	private String value;
	private CountryIdentifierType type;
}
