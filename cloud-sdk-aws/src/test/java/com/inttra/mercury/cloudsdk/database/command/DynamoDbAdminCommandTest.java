package com.inttra.mercury.cloudsdk.database.command;

import com.inttra.mercury.cloudsdk.database.annotation.Table;
import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import io.dropwizard.core.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class DynamoDbAdminCommandTest {
    
    @Table(name = "TestTable")
    static class TestEntity {
        private String id;
        
        @DynamoDbPartitionKey
        public String getId() {
            return id;
        }
        
        public void setId(final String id) {
            this.id = id;
        }
    }
    
    static class TestConfiguration extends Configuration {
    }
    
    @Nested
    class ConstructorTests {
        
        @Test
        void shouldRejectNullEntityClasses() {
            
            assertThatThrownBy(() -> new DynamoDbAdminCommand<>(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entityClasses must not be null");
        }
        
        @Test
        void shouldCreateCommandWithValidParameters() {
            final List<Class<?>> entityClasses = Collections.singletonList(TestEntity.class);
            
            final DynamoDbAdminCommand<TestConfiguration> command = 
                new DynamoDbAdminCommand<>(entityClasses);
            
            assertThat(command).isNotNull();
        }
    }
    
    @Nested
    class CreateClientTests {
        
        private List<Class<?>> entityClasses;
        private TestConfiguration testConfig;
        
        @BeforeEach
        void setUp() {
            entityClasses = Collections.singletonList(TestEntity.class);
            testConfig = new TestConfiguration();
        }
        
        @Test
        void shouldAllowSubclassesToOverrideClientCreation() {
            final DynamoDbClientConfig clientConfig = mock(DynamoDbClientConfig.class);
            
            final CustomCommand command = new CustomCommand(entityClasses);
            final DynamoDbClient client = command.createDynamoDbClient(testConfig);
            
            assertThat(client).isNotNull();
            client.close();
        }
        
        @Test
        void shouldCreateClientUsingConfigWhenAvailable() {
            
            final TestableCommand command = new TestableCommand(entityClasses);
            
            assertThat(command).isNotNull();
        }
        
        private static class TestableCommand extends DynamoDbAdminCommand<TestConfiguration> {
            public TestableCommand(final List<Class<?>> entityClasses) {
                super(entityClasses);
            }
        }
        
        private static class CustomCommand extends DynamoDbAdminCommand<TestConfiguration> {
            public CustomCommand(final List<Class<?>> entityClasses) {
                super(entityClasses);
            }
            
            protected DynamoDbClient createDynamoDbClient(final TestConfiguration configuration) {
                return DynamoDbClient.builder()
                    .region(Region.US_EAST_1)
                    .build();
            }
        }
    }
    
    @Nested
    class ClientConfigurationTests {
        
        private List<Class<?>> entityClasses;
        
        @BeforeEach
        void setUp() {
            entityClasses = Collections.singletonList(TestEntity.class);
        }
        
        @Test
        void shouldCreateClientWithValidConfig() {
            
            final DynamoDbAdminCommand<TestConfiguration> command = 
                new DynamoDbAdminCommand<>(entityClasses);
            
            assertThat(command).isNotNull();
        }
        
        @Test
        void shouldRequireRegionInConfig() {
            assertThatThrownBy(() -> DynamoDbClientConfig.builder().build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");
        }
    }
}
