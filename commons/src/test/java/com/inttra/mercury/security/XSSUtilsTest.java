package com.inttra.mercury.security;

import org.junit.Assert;
import org.junit.Test;

public class XSSUtilsTest {

    @Test
    public void validateForXSSPattern() {
        String request = "{\n" +
                "    \"firstName\": \"First Name\",\n" +
                "    \"surName\": \"Beta\",\n" +
                "    \"middleName\": \"Test\",\n" +
                "    \"companyId\": 1000,\n" +
                "    \"loginName\": \"rapid7BetaTes35t@e2open.com\",\n" +
                "    \"primaryPhone\": \"99999999\",\n" +
                "    \"emailAddress\": \"sandeep.gonthkar@e2open.com\",\n" +
                "    \"roles\": [\n" +
                "        \"NETWORK_USER\"\n" +
                "    ]\n" +
                "}";

        Assert.assertFalse(XSSUtils.matchedXSSPattern(request));
    }

    @Test
    public void validateForXSSPatternEx1() {
        String request = "{\n" +
                "    \"firstName\": \"<script>alert('Rapid7');</script>\",\n" +
                "    \"surName\": \"Beta\",\n" +
                "    \"middleName\": \"Test\",\n" +
                "    \"companyId\": 1000,\n" +
                "    \"loginName\": \"rapid7BetaTes35t@e2open.com\",\n" +
                "    \"primaryPhone\": \"99999999\",\n" +
                "    \"emailAddress\": \"sandeep.gonthkar@e2open.com\",\n" +
                "    \"roles\": [\n" +
                "        \"NETWORK_USER\"\n" +
                "    ]\n" +
                "}";

        Assert.assertTrue(XSSUtils.matchedXSSPattern(request));
    }
}