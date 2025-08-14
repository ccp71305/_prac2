package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Preference {
    private String attName;

    private String attDisplayName;

    private String preferenceName;

    private String preferenceDisplayName;
}
