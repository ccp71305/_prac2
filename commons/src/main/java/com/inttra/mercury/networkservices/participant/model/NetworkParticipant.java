package com.inttra.mercury.networkservices.participant.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a network participant in the Mercury platform.
 * This model contains participant information including identification details,
 * addresses, module status, and relationship hierarchies used for participant
 * management and service access control across the platform.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public class NetworkParticipant {

    private int id;

    private String name;

    private String name1;

    private String name2;

    private boolean registered;

    private boolean headquarter;

    private String inttraCompanyId;

    private Integer globalParentId;

    private List<Address> address;

    private String scacCode;

    private List<ParticipantModule> moduleStatus;
    
    //Sales Force Global ID not the same as GlobalParentID
    private String globalId;

    public NetworkParticipant(int id, String name, String inttraCompanyId, Integer globalParentId) {
        this.id = id;
        this.name = name;
        this.inttraCompanyId = inttraCompanyId;
        this.globalParentId = globalParentId;
        this.address = new ArrayList<>();
    }
}
