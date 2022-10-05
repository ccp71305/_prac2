package com.inttra.mercury.resources.util;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * This class maps a given http language header to a java Locale object 
 * so that responses can be provided in the appropriate languages
 * 
 */
public class LanguageMapper {
    
    private static Map<String, Locale> languageMap;
    
    
    private static void initializeLanguageMap() {
        languageMap = new HashMap<>();
        languageMap.put("en", Locale.ENGLISH);
        languageMap.put("ja", Locale.JAPANESE);
    }
    
    public static Locale getLocale(String languageHeader) {
        initializeLanguageMap();
        return languageMap.get(languageHeader);
    }
}
