package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDetails {
    private String loginName;
    private Integer userId;

    private String firstName;
    private String surName;
    private String activityId;

    private String primaryPhone;
    private String emailAddress;

    private Integer companyId;
    private String companyName;

    private CompanyAddress companyAddress;

    private Boolean checkLegalAgreement;

    private Boolean newUser;
    private UserAccess userAccess;
}
