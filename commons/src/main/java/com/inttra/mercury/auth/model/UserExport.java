package com.inttra.mercury.auth.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.inttra.mercury.excel.impl.csv.CSVStringBeanSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import java.util.Date;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Export Model for User Object
 */

@AllArgsConstructor
@NoArgsConstructor
@Builder(builderMethodName = "newBuilder")
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
        "userId", "legacyUserId", "firstName", "middleName", "surName", "companyName", "companyId",
        "globalId", "street1", "street2", "street3", "city", "country", "state", "zipcode", "loginName", "primaryPhone", "mobilePhone", "fax", "emailAddress", "secondaryEmailAddress", "roles",
        "lastLogin", "userStatus", "legacyUser", "idpProvider"
})
public class UserExport {

    @JsonProperty("User ID")
    private Integer userId;

    @JsonProperty("Legacy User ID")
    private Integer legacyUserId;

    @JsonProperty("First Name")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String firstName;

    @JsonProperty("Last Name")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String surName;

    @JsonProperty("Middle Name")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String middleName;

    @JsonProperty("Company Name")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String companyName;

    @JsonProperty("Company ID")
    private Integer companyId;

    @JsonProperty("Global ID")
    private Integer globalId;

    @JsonProperty("street1")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String street1;

    @JsonProperty("street2")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String street2;

    @JsonProperty("street3")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String street3;

    @JsonProperty("city")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String city;

    @JsonProperty("country")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String country;

    @JsonProperty("state")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String state;

    @JsonProperty("zipcode")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String zip;

    @JsonProperty("Login Name")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String loginName;

    @JsonProperty("Primary Phone")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String primaryPhone;

    @JsonProperty("Mobile Phone")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String mobilePhone;

    @JsonProperty("Fax")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String fax;

    @JsonProperty("Email Address")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String emailAddress;

    @JsonProperty("Secondary Email Address")
    @JsonSerialize(using = CSVStringBeanSerializer.class)
    private String secondaryEmailAddress;

    @JsonProperty("Roles")
    private String roles;

    @JsonProperty("Last Login")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastLogin;

    @JsonProperty("User Status")
    private String userStatus;

    @JsonProperty("Legacy User")
    private boolean legacyUser;

    @JsonProperty("IDP Provider")
    private String idpProvider;

    public static UserExportBuilder newBuilder(@NonNull User user){
        Objects.requireNonNull(user);
        return new UserExportBuilder()
                .userId(user.getUserId())
                .legacyUserId(user.getLegacyUserId())
                .firstName(user.getFirstName())
                .surName(user.getSurName())
                .middleName(user.getMiddleName())
                .companyName(user.getCompanyName())
                .companyId(user.getCompanyId())
                .globalId(user.getGlobalId())
                .street1(user.getAddress().getStreet1())
                .street2(user.getAddress().getStreet2())
                .street3(user.getAddress().getStreet3())
                .city(user.getAddress().getCity())
                .country(user.getAddress().getCountry())
                .state(user.getAddress().getState())
                .zip(user.getAddress().getZip())
                .loginName(user.getLoginName())
                .primaryPhone(user.getPrimaryPhone())
                .mobilePhone(user.getMobilePhone())
                .fax(user.getFax())
                .emailAddress(user.getEmailAddress())
                .secondaryEmailAddress(user.getSecondaryEmailAddress())
                .roles(user.getAllRoles().stream().collect(Collectors.joining("; ")))
                .lastLogin(user.getLastLogin())
                .userStatus(user.getUserStatus())
                .legacyUser(user.isLegacyUser())
                .idpProvider(user.getIdpProvider());
    }
}
