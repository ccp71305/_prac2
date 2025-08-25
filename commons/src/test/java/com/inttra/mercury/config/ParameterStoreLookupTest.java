package com.inttra.mercury.config;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.model.CloudParameterType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link ParameterStoreLookup}.
 * @since 2.0.0
 */
class ParameterStoreLookupTest {

    private static final String PARAM_NAME = "test-param";
    private static final String PARAM_VALUE = "expected-value";

    static Stream<String> blankNames() {
        return Stream.of("", " ", null);
    }

    private CloudParameterStore mockStoreWithValue(final String value) {
        return new CloudParameterStore() {
            @Override
            public Optional<CloudParameter> getParameter(final String name) {
                return Optional.of(new CloudParameter() {
                    @Override
                    public String getName() { return PARAM_NAME; }
                    @Override
                    public String getValue() { return value; }
                    @Override
                    public CloudParameterType getType() { return CloudParameterType.STRING; }
                    @Override
                    public Instant getLastModifiedDate() { return Instant.now(); }
                    @Override
                    public String getVersion() { return "1"; }
                    @Override
                    public String getArn() { return "arn:aws:ssm:us-east-1:123456789012:parameter/test-param"; }
                });
            }
            @Override
            public Optional<CloudParameter> getParameter(final String name, final boolean decryption) {
                return getParameter(name);
            }
            @Override
            public void putParameter(final String name, final String value, final CloudParameterType type) {
                throw new UnsupportedOperationException();
            }
            @Override
            public void putParameter(final String name, final String value, final CloudParameterType type, final boolean overwrite) {
                throw new UnsupportedOperationException();
            }
            @Override
            public void replacePlaceholders(final Map<String, Object> config) {
                // no-op for test
            }
            @Override
            public List<String> describeParameters() {
                return Collections.emptyList();
            }
            @Override
            public List<String> describeParameters(final String pathPrefix) {
                return Collections.emptyList();
            }
        };
    }

    private CloudParameterStore mockStoreEmpty() {
        return new CloudParameterStore() {
            @Override
            public Optional<CloudParameter> getParameter(final String name) {
                return Optional.empty();
            }
            @Override
            public Optional<CloudParameter> getParameter(final String name, final boolean decryption) {
                return Optional.empty();
            }
            @Override
            public void putParameter(final String name, final String value, final CloudParameterType type) {
                throw new UnsupportedOperationException();
            }
            @Override
            public void putParameter(final String name, final String value, final CloudParameterType type, final boolean overwrite) {
                throw new UnsupportedOperationException();
            }
            @Override
            public void replacePlaceholders(final Map<String, Object> config) {
                // no-op for test
            }
            @Override
            public List<String> describeParameters() {
                return Collections.emptyList();
            }
            @Override
            public List<String> describeParameters(final String pathPrefix) {
                return Collections.emptyList();
            }
        };
    }

    @Nested
    class LookupTests {
        @Test
        void shouldReturnParameterValue_whenParameterExists() {
            // Arrange
            ParameterStoreLookup lookup = new ParameterStoreLookup(mockStoreWithValue(PARAM_VALUE));
            // Act
            String result = lookup.lookup(PARAM_NAME);
            // Assert
            assertThat(result).isEqualTo(PARAM_VALUE);
        }

        @Test
        void shouldThrowException_whenParameterNotFound() {
            // Arrange
            ParameterStoreLookup lookup = new ParameterStoreLookup(mockStoreEmpty());
            // Act & Assert
            assertThatThrownBy(() -> lookup.lookup(PARAM_NAME))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining(PARAM_NAME);
        }

        @ParameterizedTest
        @MethodSource("com.inttra.mercury.config.ParameterStoreLookupTest#blankNames")
        void shouldThrowException_whenParameterNameIsBlank(String blankName) {
            // Arrange
            ParameterStoreLookup lookup = new ParameterStoreLookup(mockStoreWithValue(PARAM_VALUE));
            // Act & Assert
            assertThatThrownBy(() -> lookup.lookup(blankName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parameter name cannot be blank");
        }
    }
}
