package com.inttra.mercury.config;

import com.google.common.collect.ImmutableMap;
import org.apache.commons.lang3.text.StrLookup;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class ParameterStoreConfigTransformTest {
    private final  StrLookup<String> lookup = StrLookup.mapLookup(ImmutableMap.of("/inttra/key", "the value"));
    private final ParameterStoreConfigTransform transform = new ParameterStoreConfigTransform(lookup);

    @Test
    public void shouldSubstituteAwsParamStorePlaceholders() {
        //given
        String config = "param: ${awsps:/inttra/key}";

        //when
        String transformedConfig = transform.apply(config);

        //then
        assertThat(transformedConfig).isEqualTo("param: the value");
    }

    @Test
    public void shouldIgnoreUnmatchedPlaceholder() {
        //when
        String incorrectConfig = "param: ${/inttra/key}";

        //then
        assertThat(transform.apply(incorrectConfig)).isEqualTo(incorrectConfig);
    }
}
