package com.inttra.mercury.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SecurityResources {

    private String oauthTokenValidationUri;

    private String userInfoUri;

    private String userPrincipalUri;

    private String activateUri;

    private String activateLinkExpiryDays;

    private String resetPasswordUri;

    private String resetPasswordLinkExpiryDays;

    private String userMgmtCommEmailAddress;

    private String landingPage;

}
