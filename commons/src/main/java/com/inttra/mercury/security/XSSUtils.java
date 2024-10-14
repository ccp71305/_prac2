package com.inttra.mercury.security;

import com.google.common.base.Strings;
import com.inttra.mercury.util.ResourceHelper;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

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
            boolean isUppercase = Pattern.compile("[A-Z]").matcher(value).find();
            List<String> tagsWithBothTheCases = new ArrayList<>();
            for (String htmTag : XSS_HTML_TAGS) {
                if ((value.contains(htmTag) || value.contains(htmTag + " ")) && !isUppercase) {
                    value = value.replace(htmTag, "");
                }
                if (value.contains(htmTag.toUpperCase()) || value.contains(htmTag.toUpperCase() + " ") || isUppercase){
                    String oldValue = value;
                    Pattern pattern = Pattern.compile("<[^>]*>");
                    Matcher matcher = pattern.matcher(value);
                    StringBuffer result = new StringBuffer();
                // find and replace
                    while (matcher.find()) {
                        // get the matched substring
                        String matchedSubstring = matcher.group();
                        // convert it to lowercase
                        String lowerCaseSubstring = matchedSubstring.toLowerCase();
                        // replace the matched substring with its lowercase version
                        matcher.appendReplacement(result, lowerCaseSubstring);
                    }
                    // Append the remaining part of the string
                    matcher.appendTail(result);
                    String stringAfterConvertingToLowerCase = result.toString();
                    if (stringAfterConvertingToLowerCase.contains(htmTag)) {
                        value = stringAfterConvertingToLowerCase.replace(htmTag, "");
                    }
                    else {
                        value = oldValue.replace(htmTag,"");
                    }
                }

            }
            return checkAndReplaceXSSPatterns(value);
        }
        return value;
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