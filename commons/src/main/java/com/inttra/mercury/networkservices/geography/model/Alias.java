package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Named left-to-right directed association of owner entity to referenced entity.
 * E.g. Participant #1 has an Alias for Location #3
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alias {

    private int id;
    private OwnerEntityType ownerType;
    private int ownerId;
    private String alias;
    private ReferencedEntityType refType;
    private int refId;
    private boolean prime;
    private boolean active;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date createdDateUtc;
    private String createdBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastModifiedDateUtc;
    private String lastModifiedBy;
    private boolean defaultCompany;
    private boolean defaultLocation;
    private String locationName;
}

