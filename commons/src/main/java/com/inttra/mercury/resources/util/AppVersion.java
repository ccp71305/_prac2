package com.inttra.mercury.resources.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class AppVersion {
    private String branch;
    private String commitId;
    private String describe;
    private String commitUserName;
    private String commitUserEmail;
    private String commitMessageFull;
    private String commitTime;
    private String buildTime;
    private String buildVersion;
}