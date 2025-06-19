package com.inttra.mercury.cloudsdk.email.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RawEmailContent {
    private String subject;
    private String htmlContent;
    private String textContent;
}
