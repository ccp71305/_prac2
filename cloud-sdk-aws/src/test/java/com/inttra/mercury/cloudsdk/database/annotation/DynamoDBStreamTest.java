package com.inttra.mercury.cloudsdk.database.annotation;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.StreamViewType;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

final class DynamoDBStreamTest {
    @DynamoDBStream(StreamViewType.NEW_IMAGE)
    private static class NewImageEntity {}

    @DynamoDBStream(StreamViewType.OLD_IMAGE)
    private static class OldImageEntity {}

    @DynamoDBStream(StreamViewType.NEW_AND_OLD_IMAGES)
    private static class NewAndOldImagesEntity {}

    @DynamoDBStream(StreamViewType.KEYS_ONLY)
    private static class KeysOnlyEntity {}

    private static Stream<Object[]> entities() {
        return Stream.of(
            new Object[]{NewImageEntity.class, StreamViewType.NEW_IMAGE},
            new Object[]{OldImageEntity.class, StreamViewType.OLD_IMAGE},
            new Object[]{NewAndOldImagesEntity.class, StreamViewType.NEW_AND_OLD_IMAGES},
            new Object[]{KeysOnlyEntity.class, StreamViewType.KEYS_ONLY}
        );
    }

    @Nested
    class AnnotationTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.database.annotation.DynamoDBStreamTest#entities")
        void detectsAnnotation(final Class<?> clazz, final StreamViewType expected) {
            // Act
            final DynamoDBStream annotation = clazz.getAnnotation(DynamoDBStream.class);

            // Assert
            assertThat(annotation).isNotNull();
            assertThat(annotation.value()).isEqualTo(expected);
        }
    }
}
