package com.inttra.mercury.config;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.factory.ParameterStoreClientFactory;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;

@ExtendWith(MockitoExtension.class)
class ParameterStoreLookupTest {
    
    @Mock
    private CloudParameterStore mockParameterStore;
    
    @Mock
    private CloudParameter mockParameter;
    
    @Nested
    class ConstructorTests {
        @Test
        void shouldCreateWithCustomParameterStore() {
            ParameterStoreLookup lookup = new ParameterStoreLookup(mockParameterStore);
            assertThat(lookup).isNotNull();
        }
        
        @Test
        void shouldThrowExceptionWhenParameterStoreIsNull() {
            assertThatThrownBy(() -> new ParameterStoreLookup(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Parameter store must not be null");
        }
    }
    
    @Nested
    class LookupTests {
        @Test
        void shouldReturnValueForValidParameter() {
            Mockito.when(mockParameter.toString()).thenReturn("value");
            Mockito.when(mockParameterStore.getParameter("key")).thenReturn(Optional.of(mockParameter));
            
            ParameterStoreLookup parameterStoreLookup = new ParameterStoreLookup(mockParameterStore);
            
            String result = parameterStoreLookup.lookup("key");
            
            assertThat(result).isEqualTo("value");
            Mockito.verify(mockParameterStore).getParameter("key");
        }
        
        @ParameterizedTest
        @NullAndEmptySource
        void shouldThrowExceptionForBlankParameterName(String paramName) {
            ParameterStoreLookup parameterStoreRetriever = new ParameterStoreLookup(mockParameterStore);
            
            assertThatThrownBy(() -> parameterStoreRetriever.lookup(paramName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Parameter name cannot be blank");
        }
        
        @Test
        void shouldThrowExceptionWhenParameterNotFound() {
            Mockito.when(mockParameterStore.getParameter("missing")).thenReturn(Optional.empty());
            ParameterStoreLookup parameterStoreLookup = new ParameterStoreLookup(mockParameterStore);
            
            assertThatThrownBy(() -> parameterStoreLookup.lookup("missing"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("No value found for parameter: missing");
        }
        
        @ParameterizedTest
        @ValueSource(strings = {" ", "\t", "\n"})
        void shouldThrowExceptionForWhitespaceParameterName(String paramName) {
            ParameterStoreLookup parameterStoreLookup = new ParameterStoreLookup(mockParameterStore);
            assertThatThrownBy(() -> parameterStoreLookup.lookup(paramName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Parameter name cannot be blank");
        }
    }
    
    @Nested
    class DefaultConstructorTests {
        @Test
        void shouldCreateWithDefaultConstructor() {
            // Act
            ParameterStoreLookup lookup = null;
            try {
                lookup = new ParameterStoreLookup();
            } catch (Exception e) {
                // Assert
                assertThat(e).as("Default constructor should not throw").isNull();
            }
            // Assert
            assertThat(lookup).isNotNull();
        }
        
        @Test
        void shouldCreateWithDefaultConstructorAndMockedFactory() {
            
            try (MockedStatic<ParameterStoreClientFactory> mockedFactory =
                     mockStatic(ParameterStoreClientFactory.class)) {
                mockedFactory.when(() -> ParameterStoreClientFactory.createParameterStore(org.mockito.ArgumentMatchers.any()))
                    .thenReturn(mockParameterStore);
                
                // Act
                ParameterStoreLookup lookup = new ParameterStoreLookup();
                
                // Assert
                assertThat(lookup).isNotNull();
            }
        }
    }
    
    @Nested
    class NegativeConstructorTests {
        @Test
        void throwsIfFactoryFails() {
            // Arrange
            RuntimeException expected = new IllegalArgumentException("Missing region or credentials");
            try (MockedStatic<ParameterStoreClientFactory> mockedFactory = mockStatic(
                ParameterStoreClientFactory.class)) {
                mockedFactory.when(
                        () -> ParameterStoreClientFactory.createParameterStore(org.mockito.ArgumentMatchers.any()))
                    .thenThrow(expected);
                
                // Act & Assert
                assertThatThrownBy(ParameterStoreLookup::new)
                    .isSameAs(expected);
            }
        }
    }
}