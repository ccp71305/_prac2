package com.inttra.mercury.security;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Slf4j
public class XSSUtils {

    private static final List<Pattern> XSS_REGEX_PATTERNS = buildXSSRegexPatterns();
    private static Cleaner HTML_CLEANER = new Cleaner(Safelist.none());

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

    /**
     * Check if the provide text has Html  tag.
     * Safelist.none() will remove all the html tags except literal values hence the comparison will yield
     * @param value
     * @return
     */
    public static boolean hasHTMLTags(String value) {
        if(Strings.isNullOrEmpty(value)){
            return false;
        }
        String tempValue =  value.replaceAll("[\\n\\t\\r ]", ""); // remove new line,  tab and  space characters.
        try {
            return !tempValue.equalsIgnoreCase(HTML_CLEANER.clean(Jsoup.parse(tempValue)).text());
        }
        catch (Exception ex) {
            log.error("Error while cleaning value. ", ex);
            return false;
        }
    }
}
