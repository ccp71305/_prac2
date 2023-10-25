package com.inttra.mercury.auth.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.base.Strings;
import com.inttra.mercury.util.JsonSupport;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/**
 *
 */
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@JsonInclude(JsonInclude.Include.NON_DEFAULT)
@Data
@Builder
@Slf4j
public class Token {

    public static final String INACTIVITY_TIMEOUT = "InactivityTimeout";
    public static final String FIXED_TIMEOUT = "FixedTimeout";
    public static final String ONE_TIME_USE = "OneTimeUse";

    @JsonProperty("client_id")
    private String clientId;

    @JsonProperty("user_id")
    private int userId;

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("token_type")
    private String tokenType;

    @JsonProperty("grant_type")
    private String grantType;

    @JsonProperty("token_expiry_type")
    private String tokenExpiryType;

    @JsonProperty("token_ttl")
    private int tokenTtl;

    @JsonProperty("scope")
    private String scope;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date tokenGeneratedUtc;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date tokenLastAccessUtc;

    @JsonIgnore
    private String principalDetails;

    @JsonProperty("switchCompanyId")
    private Integer switchCompanyId;

    @JsonProperty("switchLoginName")
    private String switchLoginName;

    @JsonProperty("switchUserId")
    private Integer switchUserId;

    @JsonProperty("contextSwitchType")
    private String contextSwitchType;

    @JsonProperty("forceSecurityUpgrade")
    private Boolean forceSecurityUpgrade;

    public Token(String clientId, int userId, String accessToken, String tokenType, String grantType, String tokenExpiryType,
                 int tokenTtl, String scope, Date tokenGeneratedUtc, Date tokenLastAccessUtc, String principalDetails,
                 Integer switchCompanyId, String switchLoginName, Integer switchUserId, String contextSwitchType,
                 Boolean forceSecurityUpgrade) {
        this.clientId = clientId;
        this.userId = userId;
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.grantType = grantType;
        this.tokenExpiryType = tokenExpiryType;
        this.tokenTtl = tokenTtl;
        this.scope = scope;
        this.tokenGeneratedUtc = tokenGeneratedUtc;
        this.tokenLastAccessUtc = tokenLastAccessUtc;
        this.principalDetails = principalDetails;
        this.switchCompanyId = switchCompanyId;
        this.switchLoginName = switchLoginName;
        this.switchUserId = switchUserId;
        this.contextSwitchType = contextSwitchType;
        this.forceSecurityUpgrade = forceSecurityUpgrade;
    }

    public Token() {
    }

    @JsonIgnore
    public boolean isValid() {
        Date tokenDate = null;
        if (INACTIVITY_TIMEOUT.equals(tokenExpiryType)) {
            tokenDate = tokenLastAccessUtc;
        } else if (FIXED_TIMEOUT.equals(tokenExpiryType) || ONE_TIME_USE.equals(tokenExpiryType)) {
            tokenDate = tokenGeneratedUtc;
        }
        return Optional.ofNullable(tokenDate)
                .map(this::isValid)
                .orElse(false);
    }

    private boolean isValid(final Date tokenDate) {
        return ZonedDateTime.now(ZoneOffset.UTC)
                .isBefore(addSeconds(tokenDate, tokenTtl));
    }

    private static ZonedDateTime addSeconds(Date date, Integer seconds) {
        return ZonedDateTime.ofInstant(date.toInstant(), ZoneOffset.UTC)
                .plus(seconds, ChronoUnit.SECONDS);
    }

    @JsonIgnore
    public Long getExpirationDateInEpocSecond() {

        switch (tokenExpiryType) {
            case INACTIVITY_TIMEOUT:
                return addSeconds(tokenLastAccessUtc, tokenTtl).toEpochSecond();

            case FIXED_TIMEOUT:
            case ONE_TIME_USE:
                return addSeconds(tokenGeneratedUtc, tokenTtl).toEpochSecond();

            default:
                return null;
        }
    }

    @JsonIgnore
    public InttraPrincipal getPrincipal() {
        InttraPrincipal inttraPrincipal = null;
        try {
            if(!Strings.isNullOrEmpty(this.principalDetails)) {
                if(userId > 0 && Strings.isNullOrEmpty(clientId)) {
                    // User principal
                    inttraPrincipal = JsonSupport.fromJson(this.principalDetails, User.class);
                }
                else if(userId <= 0 && !Strings.isNullOrEmpty(clientId)) {
                    // Client principal
                    inttraPrincipal = JsonSupport.fromJson(this.principalDetails, Client.class);
                }
            }
        }catch (Exception ex) {
            log.error("Error while fetching InttraPrincipal", ex);
        }
        return inttraPrincipal;
    }
}