package com.inttra.mercury.resources.util;

import lombok.Value;

@Value
public class AppVersion {
    private final String branch="";
    private final String commitId="";
    private final String describe="";
    private final String commitUserName="";
    private final String commitUserEmail="";
    private final String commitMessageFull="";
    private final String commitTime="";
    private final String buildTime="";
    private final String buildVersion="";
}