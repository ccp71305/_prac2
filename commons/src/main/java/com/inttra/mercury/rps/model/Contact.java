package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Size;
import jakarta.xml.bind.annotation.XmlElement;

@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Contact {

    @Size(max = 250)
    @XmlElement(name = "CONTACT_NAME")
    private String contactName;

    @Size(max = 50)
    @XmlElement(name = "CONTACT_TYPE")
    private ContactType contactType;

    @Size(max = 50)
    @XmlElement(name = "EMAIL")
    private String email;

    @Size(max = 50)
    @XmlElement(name = "PHONE")
    private String phone;
}
