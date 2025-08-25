package com.inttra.mercury.networkservices.subscription.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class CustomizationConfiguration {

    private Integer id;
    private String subscriptionIdentifier;
    private String module;
    private String context;
    private String displayName;
    private String name;
    private boolean areCarrierScacsRequired;
}
