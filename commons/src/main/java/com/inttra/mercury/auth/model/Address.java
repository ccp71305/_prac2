package com.inttra.mercury.auth.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@JsonInclude(JsonInclude.Include.NON_DEFAULT)
@Data
@Builder
public class Address {
    private String street1;
    private String street2;
    private String street3;
    private String city;
    private String state;
    private String country;
    private String zip;

    public Address() {
    }

    public Address(String street1, String street2, String street3, String city, String state, String country, String zip) {
        this.street1 = street1;
        this.street2 = street2;
        this.street3 = street3;
        this.city = city;
        this.state = state;
        this.country = country;
        this.zip = zip;
    }
}
