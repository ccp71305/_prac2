package com.inttra.mercury.email.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class EmailParams {

    private String preferredLanguage;

    private String userId;

    private String creatorName;

    private Set<String> emailAddress;

    private byte[] attachmentContent;

    private String attachmentType;

}
