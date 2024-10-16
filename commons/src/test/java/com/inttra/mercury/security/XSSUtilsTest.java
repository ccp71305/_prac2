package com.inttra.mercury.security;

import com.inttra.mercury.util.ResourceHelper;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;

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
        String stringWithHtml = XSSUtils.checkAndReplaceHTMLTagsAndPatterns("<a>Sample Text");
        Assert.assertEquals(stringWithHtml, ">Sample Text");
        Assert.assertNotEquals(stringWithHtml, "<p>Sample Text");
    }
    @Test
    public void validateForHTMLWithNewLineCharacterWithUpperCase() {
        String stringWithHtml = XSSUtils.checkAndReplaceHTMLTagsAndPatterns("<IMG>Sample Text");
        Assert.assertEquals(stringWithHtml, ">Sample Text");
        Assert.assertNotEquals(stringWithHtml, "<IMG>Sample Text");
    }

    @Test
    public void validateForHTMLWithNewLineCharacterWithMixCase() {
        String stringWithHtml = XSSUtils.checkAndReplaceHTMLTagsAndPatterns("<ImG>Sample Text");
        Assert.assertEquals(stringWithHtml, ">Sample Text");
        Assert.assertNotEquals(stringWithHtml, "<ImG>Sample Text");
    }

    @Test
    public void validateForHTMLWithNewLineCharacterWithMixCaseForNotHtml() {
        String stringWithHtml = XSSUtils.checkAndReplaceHTMLTagsAndPatterns("<VEnkat>Sample Text");
        Assert.assertEquals(stringWithHtml, "<VEnkat>Sample Text");
        Assert.assertNotEquals(stringWithHtml, "<venkat>Sample Text");
    }

    @Test
    public void testForXSSAllowedValuesForHTMLValidation() throws IOException {
        ArrayList<String> allowedTxtAsList = getResource("xss/allowedtext.txt");
        ArrayList<String> allowedTxtAsListAfterClean = new ArrayList<>();
        for (String ac : allowedTxtAsList) {
            allowedTxtAsListAfterClean.add(XSSUtils.checkAndReplaceHTMLTagsAndPatterns(ac));
        }
        Assert.assertEquals(allowedTxtAsListAfterClean.toString(), allowedTxtAsList.toString());
    }

    @Test
    public void testForXSSBlockedValuesForHTMLValidation() throws IOException {
        ArrayList<String> blockedTxtAsList = getResource("xss/blockedtext.txt");
        ArrayList<String> blockedAfterTxtAsList = getResource("xss/blockedaftertext.txt");
        ArrayList<String> blockedTxtAsListAfterClean = new ArrayList<>();
        for (String bt : blockedTxtAsList) {
            blockedTxtAsListAfterClean.add(XSSUtils.checkAndReplaceHTMLTagsAndPatterns(bt));
        }
        Assert.assertEquals(blockedAfterTxtAsList.toString(), blockedTxtAsListAfterClean.toString());

    }

    @Test
    public void validateForPattren() {
        String request = "{\n" +
                "    \"firstName\": \"First Name<script alert('firstnameTest'); ></script>\",\n" +
                "    \"surName\": \"Betaeval(text)\",\n" +
                "    \"middleName\": \"Test<script src= \"jdjds.js\">\",\n" +
                "    \"companyId\": 1000,\n" +
                "    \"loginName\": \"src=\"<?[test$&//=_}\"rapid7BetaTes35t@e2open.com\",\n" +
                "    \"primaryPhone\": \"99999999\",\n" +
                "    \"emailAddress\": \"sandeep.gonthkar@e2open.com\",\n" +
                "    \"roles\": [\n" +
                "        \"NETWORK_USER\"\n" +
                "    ]\n" +
                "}";
        String requestAfterPattrenCheck = "{\n" +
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

        Assert.assertEquals(XSSUtils.checkAndReplaceXSSPatterns(request), requestAfterPattrenCheck);
    }

    @Test
    public void validateForpattrenExp2() {
        String request = "{\n" +
                "    \"firstName\": \"First Name javascript:hello\",\n" +
                "    \"surName\": \"Beta\",\n" +
                "    \"middleName\": \"Test\",\n" +
                "    \"companyId\": 1000,\n" +
                "    \"loginName\": \"javascript:rapid7BetaTes35t@e2open.com\",\n" +
                "    \"primaryPhone\": \"99999999\",\n" +
                "    \"emailAddress\": \"sandeep.gonthkar@e2open.com\",\n" +
                "    \"roles\": [\n" +
                "        \"NETWORK_USER\"\n" +
                "    ]\n" +
                "}";
        String requestAfterclean = "{\n" +
                "    \"firstName\": \"First Name hello\",\n" +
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
        Assert.assertEquals(XSSUtils.checkAndReplaceXSSPatterns(request), requestAfterclean);
    }


    public ArrayList<String> getResource(String filename) throws IOException {
        String specialCharacters = ResourceHelper.getResourceAsString(filename);
        ArrayList<String> resourceAsList = new ArrayList<>();
        specialCharacters.lines().forEach(sc -> {
            resourceAsList.add(sc);
        });
        return resourceAsList;
    }
}