package com.inttra.mercury.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 *
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PartnerDetail {
    private String partnerName;
    private String partnerURL;
    private String responseType;
}
