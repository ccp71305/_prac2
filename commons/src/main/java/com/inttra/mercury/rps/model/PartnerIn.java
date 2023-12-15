package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlTransient;
import java.util.List;

@AllArgsConstructor
@Builder
@NoArgsConstructor
public class PartnerIn {

    @XmlElement(name = "ADDRESS_LINE1")
    @Size(max = 250)
    private String addressLine1;

    @XmlElement(name = "ADDRESS_LINE2")
    @Size(max = 250)
    private String addressLine2;

    @XmlElement(name = "ADDRESS_LINE3")
    @Size(max = 250)
    private String addressLine3;

    @XmlElement(name = "ADDRESS_LINE4")
    @Size(max = 250)
    private String addressLine4;

    @XmlElement(name = "CITY")
    @Size(max = 50)
    private String city;

    @XmlElement(name = "COUNTRY_CODE")
    @Size(max = 5)
    private String countryCode;

    @XmlElement(name = "DO_NOT_SCREEN")
    @Size(max = 5)
    private String doNotScreen;

    @XmlElement(name = "END_USER_DESIGNATION")
    @Size(max = 250)
    private EndUserDesignationType endUserDesignation;

    @XmlElement(name = "IS_ACTIVE")
    @Size(max = 5)
    private String active;

    @XmlElement(name = "NAME")
    @NonNull
    @Size(max = 250)
    private String name;

    @XmlElement(name = "ORG_CODE")
    @Size(max = 20)
    @NonNull
    @Builder.Default
    private String organizationCode = "INTTRA";

    @XmlElement(name = "POSTAL_CODE")
    @Size(max = 20)
    private String postalCode;

    @XmlElement(name = "PTNR_ID")
    @Size(max = 50)
    @NonNull
    private String partnerId;

    @XmlElement(name = "RELATED_PARTY")
    @Size(max = 5)
    private String relatedParty;

    @XmlElement(name = "SKIP_NEW_DPL")
    @Size(max = 5)
    private String skipNewDPL;

    @XmlElement(name = "SOURCE_SYSTEM_PARTNER_ID")
    @Size(max = 50)
    private String sourceSystemPartnerId;

    @XmlElement(name = "STATE_CODE")
    @Size(max = 5)
    private String stateCode;

    @Valid
    @XmlElement(name = "PARTNER_CONTACT")
    private List<Contact> contacts;

    @Valid
    @XmlElement(name = "PARTNER_TYPE")
    private List<PartnerType> partnerTypes;


    @XmlTransient
    public String getPartner_Id() {
        return this.partnerId;
    }
}
