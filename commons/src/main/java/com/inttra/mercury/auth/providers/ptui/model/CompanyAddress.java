package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CompanyAddress {
    private String addressLine1;
    private String addressLine2;
    private String addressLine3;
    private String cityName;
    private String stateName;
    private String countryName;
    private String postalCode;
    private String countryUNCode;
}
