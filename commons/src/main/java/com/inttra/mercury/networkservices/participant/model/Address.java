package com.inttra.mercury.networkservices.participant.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Represents a participant address with location and contact information.
 * This model contains address details including street information, geographical
 * coordinates, and contact data used for participant location management
 * and communication across the Mercury platform.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Address {

    public enum AddressType {Primary}

    private int id;

    private AddressType type;

    @Size(max = 40)
    private String street1;

    @Size(max = 40)
    private String street2;

    @Size(max = 40)
    private String street3;

    @Size(max = 17)
    private String postalCode;

    @Size(max = 256)
    private String city;

    @Size(max = 70)
    private String subdivision;

    @Size(max = 70)
    private String country;

    private String latitude;

    private String longitude;

    @Size(max = 35)
    private String geoLocationId;

    @Size(max = 256)
    private String url;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date lastModifiedDateUtc;

    @Size(max = 35)
    private String lastModifiedBy;

}
