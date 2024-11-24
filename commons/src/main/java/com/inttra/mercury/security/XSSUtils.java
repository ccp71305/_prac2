package com.inttra.mercury.security;

import com.google.common.base.Strings;
import com.inttra.mercury.util.ResourceHelper;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.lang.String;
import org.apache.commons.lang3.StringUtils;

@Slf4j
public class XSSUtils {

    private static final List<Pattern> XSS_REGEX_PATTERNS = buildXSSRegexPatterns();
    private static final String htmlTags = "xss-validation/htmltags.txt";
    private static final List<String> XSS_HTML_TAGS;

    static {
        try {
            XSS_HTML_TAGS = loadHtmlTags();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    //Loading Html tags to a list

    /**
     * All the Html tags in the resource file will be loaded into the htmlTagsAsStr
     **/
    private static List<String> loadHtmlTags() throws IOException {
        String htmlTagsAsStr = ResourceHelper.getResourceAsString(htmlTags);
        return htmlTagsAsStr.lines().collect(Collectors.toList());
    }


    //Building the buildXSSRegexPatterns
    private static List<Pattern> buildXSSRegexPatterns() {
        return Arrays.asList(
                // Avoid anything in a src='...' type of expression
                Pattern.compile("src[\r\n]*=[\r\n]*\\\'(.*?)\\\'", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL),
                Pattern.compile("src[\r\n]*=[\r\n]*\\\"(.*?)\\\"", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL),

                // Remove any </script> tag
                Pattern.compile("</script>", Pattern.CASE_INSENSITIVE),

                // Remove any <script ...> tag
                Pattern.compile("<script(.*?)>", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL),

                // Avoid eval(...) expressions
                Pattern.compile("eval\\((.*?)\\)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL),

                // Avoid expression(...) expressions
                Pattern.compile("expression\\((.*?)\\)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL),

                // Avoid javascript:... expressions
                Pattern.compile("javascript:", Pattern.CASE_INSENSITIVE),

                // Avoid vbscript:... expressions
                Pattern.compile("vbscript:", Pattern.CASE_INSENSITIVE),

                // Avoid onload= expressions
                Pattern.compile("onload(.*?)=", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE | Pattern.DOTALL)
        );
    }

    /**
     * Boolean Function returns True if Patterns matched
     *
     * @param request
     * @return
     */
    public static boolean matchedXSSPattern(String request) {
        return !Strings.isNullOrEmpty(request) &&
                XSS_REGEX_PATTERNS.stream().anyMatch(pattern -> pattern.matcher(request).find());
    }

    /**
     * Check if the provide text has Html tag.
     * checkAndReplaceHTMLTagsAndPatterns will check the Values and prreplace with an "" in place of Html tag
     * "Sample Test<p></p>" = "Sample Test></p>"
     *
     * @param value
     * @return
     */
    //checks for the Html tags and also the Patterns in the value
    public static String checkAndReplaceHTMLTagsAndPatterns(String value) {
        if (!Strings.isNullOrEmpty(value)) {
                for (String htmlTag : XSS_HTML_TAGS) {
                    while (checkForHtmlTags(htmlTag,value)){
                        value = value.replaceAll("(?i)"+htmlTag,"");
                    }
                }
            return checkAndReplaceXSSPatterns(value);
        }
        return value;
    }

    private static boolean checkForHtmlTags(String htmlTag, String value) {
        if (StringUtils.containsIgnoreCase(value,htmlTag) || StringUtils.containsIgnoreCase(value,htmlTag+" ")) {
            return true;
        }
        return false;
    }

    /**
     * Check for the Patterns if present in the value then replace the Matched value with "".
     *
     * @param value
     * @return
     */
    public static String checkAndReplaceXSSPatterns(String value) {
        if (matchedXSSPattern(value)) {
            for (Pattern pattern : XSS_REGEX_PATTERNS) {
                Matcher matcher = pattern.matcher(value);
                value = matcher.replaceAll("");
            }
            return value;
        } else {
            return value;
        }
    }
}