package com.inttra.mercury.auth.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.security.Principal;
import java.util.HashSet;
import java.util.Set;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class InttraPrincipal implements Principal {

    private Integer networkParticipantId;

    private String id;

    private String channel;

    private String principalType;

    private Integer companyId;

    private Set<String> roles;

    private Set<String> legacyRoles;

    private String companyName;

    private Integer legacyId;

    public InttraPrincipal() {
    }

    @Override
    public String getName() {
        return null;
    }

    public String calcFullName() {
        return getName();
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
}
