package com.inttra.mercury.config;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class TrimConfigCommentsTransformTest {
    private String dirtyConfig;
    private String clearConfig;

    @Before
    public void setUp() throws IOException, URISyntaxException {
        dirtyConfig = getContent("config/dirtyConfig.yaml");
        clearConfig = getContent("config/clearConfig.yaml");
    }

    private String getContent(String file) throws URISyntaxException, IOException {
        URI fileLocation = this.getClass().getClassLoader().getResource(file).toURI();
        return Files.lines(Paths.get(fileLocation))
                .collect(Collectors.joining(TrimConfigCommentsTransform.LINE_SEPARATOR));
    }

    @Test
    public void shouldClearComments() {
        //when
        String clearedConfig = new TrimConfigCommentsTransform().apply(dirtyConfig);

        //then
        assertThat(clearedConfig).isEqualTo(clearConfig);
    }
}
