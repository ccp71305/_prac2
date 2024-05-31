package com.inttra.mercury.security;

import com.inttra.mercury.util.ResourceHelper;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;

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

    @Test
    public void validateForHTMLWithNewLineCharacter() {
        Assert.assertTrue(XSSUtils.hasHTMLTags("<p>5 is \n &lt; \t6.</p>"));
        Assert.assertFalse(XSSUtils.hasHTMLTags("\n This is my \r name  \t"));
    }

    @Test
    public void testForXSSAllowedValuesForHTMLValidation() throws IOException {
        String specialCharacters = ResourceHelper.getResourceAsString("xss/allowedtext.txt");
        specialCharacters.lines().forEach(sc -> {
            System.out.println("allowed text : " + sc);
            Assert.assertFalse(XSSUtils.hasHTMLTags(sc));
        });
    }

    @Test
    public void testForXSSBlockedValuesForHTMLValidation() throws IOException {
        String specialCharacters = ResourceHelper.getResourceAsString("xss/blockedtext.txt");
        specialCharacters.lines().forEach(sc -> {
            System.out.println("blocked text: " + sc);
            Assert.assertTrue(XSSUtils.hasHTMLTags(sc));
        });
    }
}