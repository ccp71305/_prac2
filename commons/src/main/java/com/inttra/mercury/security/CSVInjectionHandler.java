package com.inttra.mercury.security;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * Handler to identify CSV injection values and escape it
 * As per OWASP recommendation (https://owasp.org/www-community/attacks/CSV_Injection)
 *      All the string value that include the below list of characters must be prefixed by Single Quote (')
 *      1. Equals to (=)
 *      2. Plus (+)
 *      3. Minus (-)
 *      4. At (@)
 *      5. Tab (0x09)
 *      6. Carriage return (0x0D)
 */

@Slf4j
public class CSVInjectionHandler {

    private static final String CSV_INJECTION_REGEX_PATTERN = "([\\+\\-\\=\\@\\t\\r\\n])+(.*)";
    private static final Pattern CSV_REGEX_PATTERN = Pattern.compile(CSV_INJECTION_REGEX_PATTERN, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
    private static final String CSV_INJECTION_PREFIX = "'";

    public static String escapeValue(String value) {
        if(!Strings.isNullOrEmpty(value) && CSV_REGEX_PATTERN.matcher(value).matches()) {
            return CSV_INJECTION_PREFIX + value;
        }
        return value;
    }
}
