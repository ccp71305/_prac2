package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Customization model representing specific customizations applied to subscription configurations.
 * Contains customization settings including enablement flags, names, and carrier-specific
 * configurations for tailored subscription processing behavior.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Customization {
    boolean enabled;
    String name;
    List<String> carrierSCACs;
}
