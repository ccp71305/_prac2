package com.inttra.mercury.networkservices.subscription.model;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Customization {

    @NotNull
    boolean enabled;

    @NotNull
    String name;

    List<String> carrierSCACs;
}
