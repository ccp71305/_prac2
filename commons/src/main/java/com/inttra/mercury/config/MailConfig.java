package com.inttra.mercury.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MailConfig {
    private String senderEmailAddress;
    private String replyToEmailAddress;
    private String copyToEmailAddress;
    private Boolean removeNestedEmailTag;
}
