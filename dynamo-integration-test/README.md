# DynamoDB Integration Test Framework

> This framework uses DynamoDB Local (embedded) for blazing-fast integration tests without any Docker dependency.

A reusable Maven module for DynamoDB integration testing using AWS SDK 2.x and DynamoDB Local (embedded).

## Overview

This module provides a comprehensive framework for writing integration tests against DynamoDB using:
- **AWS SDK 2.x** (DynamoDB and DynamoDB Enhanced Client)
- **JUnit 5** for test execution
- **DynamoDB Local** for embedded in-memory DynamoDB instance
- **AssertJ** for fluent assertions

## Why This Framework?

- ✅ **No Docker Required** - DynamoDB Local runs as an embedded server
- ✅ **~10x Faster** - In-process execution vs Docker container startup
- ✅ **Automatic Lifecycle** - Server starts/stops automatically
- ✅ **Pre-configured Clients** - Standard and Enhanced clients ready to use
- ✅ **Rich Utilities** - Helper methods for common operations
- ✅ **Clean Tests** - Automatic table cleanup
- ✅ **Well Documented** - Comprehensive guides and examples

## Features

- ✅ Automatic DynamoDB Local embedded server lifecycle management
- ✅ Pre-configured DynamoDB clients (standard and enhanced)
- ✅ Base test class with common utilities
- ✅ Helper methods for table creation, GSI management, and key building
- ✅ Sample test entity demonstrating annotation usage
- ✅ Clean separation of test infrastructure from business logic
- ✅ **No Docker required** - DynamoDB Local runs as an embedded server

## Maven Dependency

Add this dependency to your module's `pom.xml`:

```xml
<dependency>
    <groupId>com.inttra.mercury</groupId>
    <artifactId>dynamo-integration-test</artifactId>
    <version>${dependency.version}</version>
    <scope>test</scope>
</dependency>
```

## Quick Start

### 1. Basic Integration Test

Create a test class that extends `BaseDynamoDbIT`:

```java
package com.example.mymodule.integration;

import com.inttra.mercury.test.dynamodb.BaseDynamoDbIT;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;

import static org.assertj.core.api.Assertions.assertThat;

class MyEntityRepositoryIT extends BaseDynamoDbIT {

    @Test
    void shouldSaveAndRetrieveEntity() {
        // Given: Create table for your entity
        DynamoDbTable<MyEntity> table = createTable("my-entity-table", MyEntity.class);
        
        MyEntity entity = MyEntity.builder()
            .id("test-id")
            .name("test-name")
            .build();
        
        // When: Save entity
        table.putItem(entity);
        
        // Then: Retrieve and verify
        MyEntity retrieved = table.getItem(buildPartitionKey("test-id"));
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getName()).isEqualTo("test-name");
    }
}
```

### 2. Entity Class with Annotations

Define your entity class with proper AWS SDK 2.x annotations:

```java
package com.example.mymodule.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamoDbBean
public class MyEntity {
    
    private String id;
    private String name;
    private String status;
    
    @DynamoDbPartitionKey
    public String getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }
    
    public String getStatus() {
        return status;
    }
}
```

### 3. Testing with Composite Keys

For entities with both partition and sort keys:

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamoDbBean
public class OrderItem {
    
    private String orderId;
    private String itemId;
    private Integer quantity;
    
    @DynamoDbPartitionKey
    public String getOrderId() {
        return orderId;
    }
    
    @DynamoDbSortKey
    public String getItemId() {
        return itemId;
    }
    
    public Integer getQuantity() {
        return quantity;
    }
}
```

Test with composite keys:

```java
@Test
void shouldQueryByCompositeKey() {
    DynamoDbTable<OrderItem> table = createTable("order-items", OrderItem.class);
    
    OrderItem item = OrderItem.builder()
        .orderId("order-123")
        .itemId("item-456")
        .quantity(5)
        .build();
    
    table.putItem(item);
    
    // Retrieve using composite key
    Key key = buildCompositeKey("order-123", "item-456");
    OrderItem retrieved = table.getItem(key);
    
    assertThat(retrieved).isNotNull();
    assertThat(retrieved.getQuantity()).isEqualTo(5);
}
```

### 4. Testing with Global Secondary Indexes (GSI)

Define entity with GSI:

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamoDbBean
public class Product {
    
    private String productId;
    private String category;
    private String brandName;
    private Double price;
    
    @DynamoDbPartitionKey
    public String getProductId() {
        return productId;
    }
    
    @DynamoDbSecondaryPartitionKey(indexNames = "category-brand-index")
    public String getCategory() {
        return category;
    }
    
    @DynamoDbSecondarySortKey(indexNames = "category-brand-index")
    public String getBrandName() {
        return brandName;
    }
    
    public Double getPrice() {
        return price;
    }
}
```

Test with GSI:

```java
@Test
void shouldQueryUsingGsi() {
    // Create table with GSI
    String tableName = "products";
    GlobalSecondaryIndex gsi = createGsi("category-brand-index", "category", "brandName");
    
    createTableWithGsi(
        tableName,
        "productId", ScalarAttributeType.S,
        null, null,
        List.of(gsi)
    );
    
    DynamoDbTable<Product> table = enhancedClient.table(tableName, TableSchema.fromBean(Product.class));
    
    // Insert test data
    table.putItem(Product.builder()
        .productId("prod-1")
        .category("Electronics")
        .brandName("BrandA")
        .price(99.99)
        .build());
    
    // Query using GSI
    DynamoDbIndex<Product> index = table.index("category-brand-index");
    QueryConditional queryConditional = QueryConditional
        .keyEqualTo(Key.builder()
            .partitionValue("Electronics")
            .sortValue("BrandA")
            .build());
    
    PageIterable<Product> results = index.query(queryConditional);
    List<Product> products = results.items().stream().collect(Collectors.toList());
    
    assertThat(products).hasSize(1);
    assertThat(products.get(0).getProductId()).isEqualTo("prod-1");
}
```

## Available Utility Methods

### Table Management

- `createTable(String tableName, Class<T> entityClass)` - Creates a table with default configuration
- `createTableWithGsi(...)` - Creates a table with GSI indexes
- `deleteTableIfExists(String tableName)` - Deletes a table if it exists

### Key Building

- `buildPartitionKey(String partitionKeyValue)` - Builds a partition-only key
- `buildCompositeKey(String partitionKeyValue, String sortKeyValue)` - Builds a composite key

### GSI Management

- `createGsi(String indexName, String partitionKey, String sortKey)` - Creates a GSI configuration

### Client Access

- `getDynamoDbClient()` - Returns the standard DynamoDB client
- `getEnhancedClient()` - Returns the DynamoDB Enhanced client
- `getTestConfig()` - Returns test configuration (endpoint, region, credentials)

## Advanced Usage

### Custom Table Configuration

```java
@Test
void shouldCreateTableWithCustomConfiguration() {
    String tableName = "custom-table";
    
    // Define multiple GSIs
    GlobalSecondaryIndex gsi1 = createGsi("gsi-1", "gsi1Pk", "gsi1Sk");
    GlobalSecondaryIndex gsi2 = createGsi("gsi-2", "gsi2Pk", null);
    
    createTableWithGsi(
        tableName,
        "pk", ScalarAttributeType.S,
        "sk", ScalarAttributeType.S,
        List.of(gsi1, gsi2)
    );
    
    // Use the table...
}
```

### Direct Client Usage

If you need direct access to clients:

```java
@Test
void shouldUseRawDynamoDbClient() {
    DynamoDbClient client = getDynamoDbClient();
    
    // Use raw client for low-level operations
    ListTablesResponse response = client.listTables();
    assertThat(response.tableNames()).isEmpty();
}
```

### Batch Operations

```java
@Test
void shouldPerformBatchOperations() {
    DynamoDbTable<MyEntity> table = createTable("batch-test", MyEntity.class);
    
    // Batch write
    WriteBatch.Builder<MyEntity> batchBuilder = WriteBatch.builder(MyEntity.class)
        .mappedTableResource(table);
    
    for (int i = 0; i < 25; i++) {
        batchBuilder.addPutItem(MyEntity.builder()
            .id("id-" + i)
            .name("name-" + i)
            .build());
    }
    
    enhancedClient.batchWriteItem(r -> r.addWriteBatch(batchBuilder.build()));
    
    // Verify
    PageIterable<MyEntity> results = table.scan();
    assertThat(results.items().stream().count()).isEqualTo(25);
}
```

## Configuration

### DynamoDB Local Configuration

The framework uses DynamoDB Local (embedded) by default. The server:
- Runs in-memory (no persistence between test runs)
- Starts on a random available port
- Requires no Docker installation
- SQLite native libraries are automatically managed

### Test Isolation

Each test method gets:
- Fresh DynamoDB clients (shared across test class)
- Automatic table cleanup after each test
- Isolated DynamoDB Local server per test class

## Troubleshooting

### Native Library Errors

**Error:** `Cannot find sqlite4java native libraries`

**Solution:** The Maven build automatically copies native libraries. Ensure you run:
```bash
mvn clean test
```

### Port Already in Use

**Error:** `Address already in use`

**Solution:** DynamoDB Local uses random ports, but if issues persist:
- Stop any manually running DynamoDB Local instances
- Check for zombie processes: `ps aux | grep DynamoDBLocal`

### Table Already Exists

**Error:** `ResourceInUseException: Table already exists`

**Solution:** The framework automatically cleans up tables after each test. If you see this error, ensure you're not creating the same table twice in a single test.

## Best Practices

1. **Use meaningful table names** - Makes debugging easier
2. **Clean up resources** - The framework does this automatically, but be aware of what's being created
3. **Use AssertJ** - For readable and maintainable assertions
4. **Leverage builders** - Use Lombok `@Builder` for clean test data creation
5. **Test GSI queries separately** - Keeps tests focused and easier to understand
6. **Use parameterized tests** - For testing multiple scenarios with same logic

## Integration with cloud-sdk-aws

See the example in `cloud-sdk-aws/src/test/java/com/inttra/mercury/cloudsdk/database/integration/` for real-world usage patterns.

## Requirements

- Java 17+
- Maven 3.8+
- **No Docker required!**

## Dependencies

This module includes:
- AWS SDK 2.x (DynamoDB, DynamoDB Enhanced)
- JUnit 5
- DynamoDB Local (embedded)
- AssertJ
- Lombok
- SLF4J with Logback

## License

Internal use only - Inttra Mercury Services Commons

## Support

For questions or issues, contact the Mercury platform team.
