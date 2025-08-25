package com.inttra.mercury.networkservices.participant.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Represents a submodule entitlement for network participants.
 * This model contains entitlement information including participant associations,
 * submodule access permissions, and metadata used for access control and
 * permission management within the Mercury platform modules.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubModuleEntitlement {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer id;

    @Positive
    private int networkParticipantId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private int submoduleId;

    @NotEmpty
    private String subModule;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Date lastModifiedDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String lastModifiedBy;

}
