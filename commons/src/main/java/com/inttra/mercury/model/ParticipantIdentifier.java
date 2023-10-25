package com.inttra.mercury.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ParticipantIdentifier {

    @NotNull
    private ParticipantIdentifierType type;

    private Integer networkParticipantId;

    private String inttraCompanyId;


    @JsonIgnore
    public void validate() {
        if(type == null) {
            throw new IllegalStateException("Invoke validate method, when at least 'Type' is assigned");
        }

        switch (type) {
            case NetworkParticipantId:
                if(networkParticipantId == null &&  networkParticipantId <= 0) {
                    throw new IllegalArgumentException("NetworkParticipantId has to be non zero positive number");
                }
                break;

            case INTTRACompanyId:
                if(Strings.isNullOrEmpty(inttraCompanyId)) {
                    throw new IllegalArgumentException("Inttra Company Id cannot be empty");
                }
                break;

            default:
                throw new IllegalArgumentException("Invalid Participant Identifier type value " + type);
        }
    }
}
