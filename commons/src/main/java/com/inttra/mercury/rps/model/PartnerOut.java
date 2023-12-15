package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlTransient;

@AllArgsConstructor
@Builder
@NoArgsConstructor
public class PartnerOut {

    @XmlElement(name = "EX_STATUS")
    private RpsStatus status;

    @XmlElement(name = "NAME")
    private String name;

    @XmlElement(name = "ORG_CODE")
    private String organizationCode;

    @XmlElement(name = "PTNR_ID")
    private String partnerId;

    @XmlTransient
    public RpsStatus getRPSStatus() {
        return status;
    }
}
