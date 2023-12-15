package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import jakarta.xml.bind.annotation.XmlElement;

@AllArgsConstructor
@Builder
@NoArgsConstructor
public class BusinessKey {

    @XmlElement(name = "ORG_CODE")
    @NonNull
    @Builder.Default
    private String organizationCode = "INTTRA";

    @XmlElement(name = "PTNR_ID")
    @NonNull
    private String partnerId;
}
