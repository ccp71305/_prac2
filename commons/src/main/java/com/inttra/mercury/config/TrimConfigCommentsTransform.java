package com.inttra.mercury.config;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Removes comments from the config, allows to avoid pre-processing of commented-out lines
 */
public class TrimConfigCommentsTransform implements Function<String, String> {
    public static final String YAML_COMMENT = "#";
    public static final String LINE_SEPARATOR = "\n";

    @Override
    public String apply(String config) {
        BufferedReader bufferedReader = new BufferedReader(new StringReader(config));
        return bufferedReader.lines()
                .filter(line -> !line.trim().startsWith(YAML_COMMENT))
                .collect(Collectors.joining(LINE_SEPARATOR));
    }
}
