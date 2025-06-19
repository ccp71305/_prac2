package com.inttra.mercury.cloudsdk.email.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailRequest {
    private List<String> toEmail;
    private String source;
    private String subject;
    private String contentHtml;
    private String contentText;
    private String replyToAddress;
}