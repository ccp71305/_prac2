package com.inttra.mercury.cloudsdk.database.model;

import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReflectionEntityMapperTest {
    
    static class TestEntity {
        private String id;
        private String name;
        private Integer age;
        private Boolean active;
        
        public TestEntity() {
        }
        
        public TestEntity(String id, String name, Integer age, Boolean active) {
            this.id = id;
            this.name = name;
            this.age = age;
            this.active = active;
        }
    }
    
    @Nested
    class ToAttributeMapTests {
        
        @ParameterizedTest
        @MethodSource("entityAndExpectedMap")
        void shouldMapEntityFieldsCorrectly(TestEntity entity, Map<String, Object> expected) {
            // Arrange
            EntityMapper<TestEntity, CompositeKey<String, String>> mapper = new ReflectionEntityMapper<TestEntity, CompositeKey<String, String>>(TestEntity.class, "pk", "sk");
            
            // Act
            Map<String, CloudAttributeValue> map = mapper.toAttributeMap(entity);
            
            // Assert
            expected.forEach((key, value) ->
                assertThat(map).containsKey(key)
                    .extracting(m -> m.get(key).getValue())
                    .isEqualTo(value)
            );
            assertThat(map.keySet()).containsExactlyInAnyOrderElementsOf(expected.keySet());
        }
        
        static Stream<Arguments> entityAndExpectedMap() {
            return Stream.of(
                Arguments.of(
                    new TestEntity("123", "Alice", 42, true),
                    Map.of("id", "123", "name", "Alice", "age", 42, "active", true)
                ),
                Arguments.of(
                    new TestEntity("456", null, null, false),
                    Map.of("id", "456", "active", false)
                )
            );
        }
    }
    
    @Nested
    class FromAttributeMapTests {
        
        @ParameterizedTest
        @MethodSource("attributeMapAndExpectedEntity")
        void attributeMapToEntityTests(Map<String, CloudAttributeValue> map, TestEntity expected) {
            // Arrange
            EntityMapper<TestEntity, CompositeKey<String, String>> mapper = new ReflectionEntityMapper<>(TestEntity.class, "pk", "sk");
            
            // Act
            TestEntity entity = mapper.fromAttributeMap(map);
            
            // Assert
            assertThat(entity.id).isEqualTo(expected.id);
            assertThat(entity.name).isEqualTo(expected.name);
            assertThat(entity.age).isEqualTo(expected.age);
            assertThat(entity.active).isEqualTo(expected.active);
        }
        
        static Stream<Arguments> attributeMapAndExpectedEntity() {
            return Stream.of(
                Arguments.of(
                    Map.of(
                        "id", CloudAttributeValue.ofString("abc"),
                        "name", CloudAttributeValue.ofString("Bob"),
                        "age", CloudAttributeValue.ofNumber(30),
                        "active", CloudAttributeValue.ofBoolean(false)
                    ),
                    new TestEntity("abc", "Bob", 30, false)
                ),
                Arguments.of(
                    Map.of(
                        "id", CloudAttributeValue.ofString("xyz"),
                        "active", CloudAttributeValue.ofBoolean(true)
                    ),
                    new TestEntity("xyz", null, null, true)
                ),
                Arguments.of(
                    Map.of(
                        "id", CloudAttributeValue.ofString("abc"),
                        "unknown", CloudAttributeValue.ofString("shouldBeIgnored")
                    ),
                    new TestEntity("abc", null, null, null)
                )
            );
        }
        
        @Test
        void shouldIgnoreUnknownFields() {
            // Arrange
            Map<String, CloudAttributeValue> map = new HashMap<>();
            map.put("id", CloudAttributeValue.ofString("abc"));
            map.put("unknown", CloudAttributeValue.ofString("shouldBeIgnored"));
            EntityMapper<TestEntity, CompositeKey<String, String>> mapper = new ReflectionEntityMapper<>(TestEntity.class, "pk", "sk");
            
            // Act
            TestEntity entity = mapper.fromAttributeMap(map);
            
            // Assert
            assertThat(entity.id).isEqualTo("abc");
            assertThat(entity.name).isNull();
        }
    }
    
    @Nested
    class KeyNameTests {
        
        @ParameterizedTest
        @MethodSource("keyNames")
        void shouldReturnPartitionAndSortKeyNames(String partitionKey, String sortKey) {
            // Arrange & Act
            ReflectionEntityMapper<TestEntity, CompositeKey<String, String>> mapper = new ReflectionEntityMapper<>(TestEntity.class, partitionKey, sortKey);
            
            // Assert
            assertThat(mapper.getPartitionKeyName()).isEqualTo(partitionKey);
            assertThat(mapper.getSortKeyName()).isEqualTo(sortKey);
        }
        
        static Stream<Arguments> keyNames() {
            return Stream.of(
                Arguments.of("pk", "sk"),
                Arguments.of("id", null)
            );
        }
    }
    
    @Nested
    class ErrorHandlingTests {
        
        @ParameterizedTest
        @MethodSource("invalidTypes")
        void shouldThrowForInvalidTypes(Class<?> type, String expectedMessage) {
            assertThatThrownBy(() -> new ReflectionEntityMapper<>(type, "pk", "sk"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
        }
        
        static Stream<Arguments> invalidTypes() {
            return Stream.of(
                Arguments.of((Class<?>) null, "type must not be null"), // null type
                Arguments.of(Runnable.class, "type must not be an interface"), // interface
                Arguments.of(AbstractTestEntity.class, "type must not be abstract"), // abstract class
                Arguments.of(int.class, "type must not be a primitive type"), // primitive type
                Arguments.of(String[].class, "type must not be an array type") // array type
            );
        }
        
        abstract static class AbstractTestEntity {
            String id;
        }
    }
}