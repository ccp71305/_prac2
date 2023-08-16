package com.inttra.mercury.security;

import com.google.common.base.Strings;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class XSSUtils {

    private static final List<Pattern> XSS_REGEX_PATTERNS = buildXSSRegexPatterns();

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

    public static boolean matchedXSSPattern(String request) {
        return !Strings.isNullOrEmpty(request) &&
                XSS_REGEX_PATTERNS.stream().anyMatch(pattern -> pattern.matcher(request).find());
    }
}
