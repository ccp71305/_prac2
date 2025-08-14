package com.inttra.mercury.networkservices.optionalvalidation.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents rule parameters for optional validation configuration.
 * This model contains additional parameter configurations that define
 * specific validation behavior and constraints for validation rules.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RuleParameters {
	private List<ChargeType> chargeTypes;
}
