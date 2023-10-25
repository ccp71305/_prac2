package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import javax.xml.bind.annotation.XmlElement;

@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerType {

    @XmlElement(name = "PTNR_TYPE")
    private PartnerTypeType partnerType;
}
