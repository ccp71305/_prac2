package com.inttra.mercury.auth.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.inttra.mercury.util.CollectionSupport;
import lombok.Builder;
import lombok.Data;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@JsonInclude(JsonInclude.Include.NON_DEFAULT)
@Data
@Builder
public class User extends InttraPrincipal {

    private Integer userId;
    private Integer legacyUserId;

    private String firstName;
    private String surName;
    private String middleName;

    private String companyName;
    private Integer networkParticipantId;
    private Integer companyId;
    private Integer globalId;

    private String loginName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private String primaryPhone;
    private String mobilePhone;
    private String fax;

    private String emailAddress;
    private String secondaryEmailAddress;

    private String taxId;
    private String vatId;

    private Address address;

    private String position;
    private String department;
    private String preferredLanguage;

    private Set<String> entitlements;
    private Set<String> roles;
    private Set<String> legacyRoles;
    private Set<Integer> linkedCompanies;

    private int lastLegalAgreementId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastLegalAgreementDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastLogin;

    private Integer loginFailure;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date firstFailure;

    private String userStatus;

    private String userOfacStatus;

    private boolean legacyUser;

    private String createdBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date createdDateUtc;

    private String lastModifiedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastModifiedDateUtc;

    @JsonIgnore
    private Boolean migrated;

    private String userType;

    private boolean legacyAdmin;

    private boolean forceSecurityUpgrade;

    private String idpProvider;

    private List<UserAttribute> userAttributes;

    public User(Integer userId, Integer legacyUserId, String firstName, String surName, String middleName,
                String companyName, Integer networkParticipantId, Integer companyId, Integer globalId, String loginName, String password,
                String primaryPhone, String mobilePhone, String fax, String emailAddress, String secondaryEmailAddress,
                String taxId, String vatId, Address address, String position, String department, String preferredLanguage,
                Set<String> entitlements, Set<String> roles, Set<String> legacyRoles, Set<Integer> linkedCompanies,
                int lastLegalAgreementId, Date lastLegalAgreementDate,
                Date lastLogin, Integer loginFailure, Date firstFailure, String userStatus, String userOfacStatus, boolean legacyUser,
                String createdBy, Date createdDateUtc, String lastModifiedBy, Date lastModifiedDateUtc, Boolean migrated, String userType,
                boolean legacyAdmin, boolean forceSecurityUpgrade, String idpProvider, List<UserAttribute> userAttributes) {
        this.userId = userId;
        if (userId != null && (!userId.equals(0))) {
            this.setId(String.valueOf(userId));
        }
        this.legacyUserId = legacyUserId;
        if (legacyUserId != null && (!legacyUserId.equals(0))) {
            this.setLegacyId(legacyUserId);
        }
        this.firstName = firstName;
        this.surName = surName;
        this.middleName = middleName;
        this.companyName = companyName;
        this.networkParticipantId = networkParticipantId;
        this.companyId = companyId;
        this.loginName = loginName;
        this.password = password;
        this.primaryPhone = primaryPhone;
        this.mobilePhone = mobilePhone;
        this.fax = fax;
        this.emailAddress = emailAddress;
        this.secondaryEmailAddress = secondaryEmailAddress;
        this.taxId = taxId;
        this.vatId = vatId;
        this.address = address;
        this.position = position;
        this.department = department;
        this.preferredLanguage = preferredLanguage;
        this.entitlements = entitlements;
        this.roles = roles;
        this.legacyRoles = legacyRoles;
        this.linkedCompanies = linkedCompanies;
        this.lastLegalAgreementId = lastLegalAgreementId;
        this.lastLegalAgreementDate = lastLegalAgreementDate;
        this.lastLogin = lastLogin;
        this.loginFailure = loginFailure;
        this.firstFailure = firstFailure;
        this.userStatus = userStatus;
        this.userOfacStatus = userOfacStatus;
        this.legacyUser = legacyUser;
        this.createdBy = createdBy;
        this.createdDateUtc = createdDateUtc;
        this.lastModifiedBy = lastModifiedBy;
        this.lastModifiedDateUtc = lastModifiedDateUtc;
        this.migrated = migrated;
        this.userType = userType;
        this.legacyAdmin = legacyAdmin;
        this.forceSecurityUpgrade = forceSecurityUpgrade;
        this.idpProvider = idpProvider;
        this.userAttributes = userAttributes;
        this.globalId = globalId;
    }

    public User() {
    }


    /**
     * Returns the name of this principal.
     *
     * @return the name of this principal.
     */
    @Override
    @JsonIgnore
    public String getName() {
        return loginName;
    }
    
    @Override
    public String calcFullName() {
    	return String.join(" ",  CollectionSupport.list(firstName, surName));
    }

    @JsonIgnore
    public Set<String> getAllRoles() {
        Set<String> allRoles = new HashSet<>();
        if (roles != null) {
            allRoles.addAll(roles);
        }
        if (legacyRoles != null) {
            allRoles.addAll(legacyRoles);
        }
        return allRoles;
    }
    
    @JsonIgnore
    public Integer getLegacyId() {
        if (legacyUserId != null && (!legacyUserId.equals(0))) {
            return this.legacyUserId;
        }
        return null;
    }
}
