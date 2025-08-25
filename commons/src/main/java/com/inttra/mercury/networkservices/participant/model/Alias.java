package com.inttra.mercury.networkservices.participant.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Represents a participant alias for alternative identification and naming.
 * This model contains alias information including owner relationships, reference data,
 * and metadata used for participant identification and cross-reference management
 * across different systems and contexts.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Alias {
    private int id;
    private OwnerEntityType ownerType;
    private int ownerId;
    private String alias;
    private int refId;
    private String refName;
    private boolean prime;
    private boolean active;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastModifiedDateUtc;
    private String lastModifiedBy;
    private boolean defaultCompany;
    private Integer refInttraCompanyId;
}
