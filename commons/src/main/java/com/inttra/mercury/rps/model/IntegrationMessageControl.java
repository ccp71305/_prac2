package com.inttra.mercury.rps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import jakarta.xml.bind.annotation.XmlElement;

@AllArgsConstructor
@Builder
@NoArgsConstructor
public class IntegrationMessageControl {

    @XmlElement(name = "ACTION")
    @NonNull
    private Action action;

    @XmlElement(name = "COMPANY_CODE")
    @NonNull
    @Builder.Default
    private String companyCode = "INTTRA";

    @XmlElement(name = "ORG_CODE")
    @NonNull
    @Builder.Default
    private String organizationCode = "INTTRA";

    @XmlElement(name = "PRIORITY")
    private Integer priority;

    @XmlElement(name = "MESSAGE_TYPE")
    @NonNull
    @Builder.Default
    private String messageType = "INBOUND_ENTITY_INTEGRATION";

    @XmlElement(name = "USERID")
    @NonNull
    @Builder.Default
    private String userId = "INTTRA_INTEGRATION";

    @XmlElement(name = "RECEIVER")
    private String receiver;

    @XmlElement(name = "SENDER")
    private String sender;

    @XmlElement(name = "BATCH_ID")
    private String batchId;

    @XmlElement(name = "BUS_KEY")
    @NonNull
    private BusinessKey businessKey;
}
