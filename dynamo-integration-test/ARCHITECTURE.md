# Architecture Diagram

## Module Structure

```
┌─────────────────────────────────────────────────────────────────┐
│                    dynamo-integration-test                       │
│                     Maven Module (Test Scope)                    │
└─────────────────────────────────────────────────────────────────┘
                                │
                                │ provides
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│                        Core Components                           │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  ┌──────────────────┐    ┌──────────────────┐                  │
│  │ BaseDynamoDbIT   │    │ DynamoDbExtension│                  │
│  │                  │    │                  │                  │
│  │ - clients        │    │ - lifecycle mgmt │                  │
│  │ - utilities      │    │ - container      │                  │
│  │ - cleanup        │    │ - injection      │                  │
│  └──────────────────┘    └──────────────────┘                  │
│                                                                   │
│  ┌──────────────────┐    ┌──────────────────┐                  │
│  │ TestConfig       │    │ SampleTestEntity │                  │
│  │                  │    │                  │                  │
│  │ - endpoint       │    │ - annotations    │                  │
│  │ - credentials    │    │ - example usage  │                  │
│  └──────────────────┘    └──────────────────┘                  │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
                                │
                                │ used by
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│                      registration Module                        │
│                    (Your Integration Tests)                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │  YourIT extends BaseDynamoDbIT                             │ │
│  │                                                            │ │
│  │  @Test                                                     │ │
│  │  void myTest() {                                           │ │
│  │      DynamoDbTable<Entity> table =                         │ │
│  │          createTable("my-table", Entity.class);            │ │
│  │                                                            │ │
│  │      // Your test logic                                    │ │
│  │  }                                                         │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
```

## Test Execution Flow

```
┌─────────────────────────────────────────────────────────────────┐
│ 1. JUnit 5 Test Runner                                          │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ 2. DynamoDbExtension (@ExtendWith)                              │
│    ├─ @BeforeAll: Start DynamoDB Local embedded server          │
│    ├─ Create DynamoDbClient                                     │
│    ├─ Create DynamoDbEnhancedClient                             │
│    └─ Store in JUnit ExtensionContext                           │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ 3. BaseDynamoDbIT                                               │
│    └─ @BeforeEach: Inject clients via parameter resolution      │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ 4. Your Test Class                                              │
│    ├─ @BeforeEach: Create tables                                │
│    ├─ @Test: Execute test logic                                 │
│    └─ @AfterEach: Cleanup (automatic)                           │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ 5. DynamoDbExtension                                            │
│    └─ @AfterAll: Stop DynamoDB Local server, close clients      │
└─────────────────────────────────────────────────────────────────┘
```

## Data Flow: Entity to DynamoDB

```
┌─────────────────────────────────────────────────────────────────┐
│ Java Entity Class                                               │
│                                                                   │
│ @DynamoDbBean                                                    │
│ public class Order {                                             │
│     @DynamoDbPartitionKey                                        │
│     public String getOrderId() {...}                             │
│                                                                   │
│     @DynamoDbSortKey                                             │
│     public String getCustomerId() {...}                          │
│                                                                   │
│     @DynamoDbSecondaryPartitionKey(indexNames = "email-gsi")    │
│     public String getEmail() {...}                               │
│ }                                                                │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                        TableSchema.fromBean()
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ Enhanced Client Schema                                           │
│                                                                   │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ Table Schema Metadata                                       │ │
│ │ - Partition Key: orderId (String)                           │ │
│ │ - Sort Key: customerId (String)                             │ │
│ │ - Attributes: email, orderDate, amount, etc.                │ │
│ │ - GSI: email-gsi                                            │ │
│ │   - Partition Key: email                                    │ │
│ └─────────────────────────────────────────────────────────────┘ │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                        table.putItem(order)
                                │
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│ DynamoDB Item                                                    │
│                                                                   │
│ {                                                                │
│   "orderId": {"S": "order-123"},          ← Partition Key       │
│   "customerId": {"S": "cust-456"},        ← Sort Key            │
│   "email": {"S": "customer@example.com"}, ← GSI Partition Key  │
│   "orderDate": {"S": "2024-01-15"},                             │
│   "amount": {"N": "99.99"}                                      │
│ }                                                                │
└─────────────────────────────────────────────────────────────────┘
```

## Component Dependencies

```
┌────────────────────────────────────────────────────────────────┐
│                     Your Test Class                             │
│                   EnhancedDynamoRepositoryIT                    │
└────────────────┬───────────────────────────────────────────────┘
                 │ extends
                 ↓
┌────────────────────────────────────────────────────────────────┐
│                    BaseDynamoDbIT                               │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Protected Fields:                                        │  │
│  │ - DynamoDbClient dynamoDbClient                          │  │
│  │ - DynamoDbEnhancedClient enhancedClient                  │  │
│  │ - DynamoDbTestConfig testConfig                          │  │
│  └──────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Utility Methods:                                         │  │
│  │ - createTable()                                          │  │
│  │ - createTableWithGsi()                                   │  │
│  │ - buildCompositeKey()                                    │  │
│  │ - buildPartitionKey()                                    │  │
│  │ - createGsi()                                            │  │
│  │ - deleteTableIfExists()                                  │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────┬───────────────────────────────────────────────┘
                 │ @ExtendWith
                 ↓
┌────────────────────────────────────────────────────────────────┐
│                   DynamoDbExtension                             │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Lifecycle Management:                                    │  │
│  │ - beforeAll() → Start LocalStack                         │  │
│  │ - afterAll() → Stop LocalStack                           │  │
│  └──────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Parameter Resolution:                                    │  │
│  │ - Inject DynamoDbClient                                  │  │
│  │ - Inject DynamoDbEnhancedClient                          │  │
│  │ - Inject DynamoDbTestConfig                              │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────┬───────────────────────────────────────────────┘
                 │ manages
                 ↓
┌────────────────────────────────────────────────────────────────┐
│              DynamoDB Local Embedded Server                     │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ In-Memory DynamoDB                                       │  │
│  │                                                          │  │
│  │ Configuration:                                           │  │
│  │ - Port: Dynamic (auto-selected)                          │  │
│  │ - Region: us-east-1                                      │  │
│  │ - Credentials: test/test                                 │  │
│  │ - Storage: In-Memory (no persistence)                    │  │
│  │                                                          │  │
│  │ ✅ No Docker required!                                   │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────┘
```

## Class Hierarchy

```
java.lang.Object
    │
    ├── JUnit Extension
    │       │
    │       └── DynamoDbExtension
    │           (implements BeforeAllCallback, AfterAllCallback, ParameterResolver)
    │
    └── Test Base Classes
            │
            └── BaseDynamoDbIT (abstract)
                    │
                    ├── Your custom BaseDynamoIT (optional)
                    │       │
                    │       └── EnhancedDynamoRepositoryIT
                    │
                    └── Or directly extend:
                            │
                            └── YourIntegrationTest
```

## Annotation Mapping Flow

```
@DynamoDbBean                    ┌─→ Mark class as DynamoDB entity
public class Entity {            │
                                 │
    @DynamoDbPartitionKey       ├─→ Table Partition Key (HASH)
    public String getPk() {...} │
                                 │
    @DynamoDbSortKey            ├─→ Table Sort Key (RANGE)
    public String getSk() {...} │
                                 │
    @DynamoDbAttribute("Name")  ├─→ Custom attribute name
    public String getAttr() {...}│
                                 │
    @DynamoDbSecondaryPartitionKey(indexNames = "gsi")
    public String getGsiPk() {...}├─→ GSI Partition Key
                                 │
    @DynamoDbSecondarySortKey(indexNames = "gsi")
    public String getGsiSk() {...}└─→ GSI Sort Key
}

         ↓ TableSchema.fromBean()

┌────────────────────────────────────┐
│ DynamoDB Table Structure            │
├────────────────────────────────────┤
│ Table: entity                       │
│ - PK: pk (HASH)                     │
│ - SK: sk (RANGE)                    │
│ - Attributes: Name, gsiPk, gsiSk    │
│                                     │
│ GSI: gsi                            │
│ - PK: gsiPk (HASH)                  │
│ - SK: gsiSk (RANGE)                 │
│ - Projection: ALL                   │
└────────────────────────────────────┘
```

## Maven Dependency Graph

```
cloud-sdk-aws (test scope)
    │
    └── depends on → dynamo-integration-test
                          │
                          ├── AWS SDK 2.x
                          │   ├── dynamodb
                          │   └── dynamodb-enhanced
                          │
                          ├── JUnit 5
                          │   ├── junit-jupiter-api
                          │   ├── junit-jupiter-engine
                          │   └── junit-jupiter-params
                          │
                          ├── DynamoDB Local (embedded)
                          │   ├── DynamoDBLocal
                          │   └── sqlite4java (native libs)
                          │
                          ├── AssertJ
                          │   └── assertj-core
                          │
                          └── Utilities
                              ├── lombok
                              ├── slf4j-api
                              └── logback-classic
```

## Repository Pattern Integration

```
┌─────────────────────────────────────────────────────────────────┐
│ Your Application Code (cloud-sdk-aws/src/main)                  │
│                                                                   │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ EnhancedDynamoRepository<T>                                 │ │
│ │ - save(T entity)                                            │ │
│ │ - findById(K pk, K sk)                                      │ │
│ │ - update(T entity)                                          │ │
│ │ - delete(K pk, K sk)                                        │ │
│ │ - queryByPartitionKey(K pk)                                 │ │
│ └─────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────┬───────────────────────────────┘
                                  │ tested by
                                  ↓
┌─────────────────────────────────────────────────────────────────┐
│ Integration Tests (cloud-sdk-aws/src/test)                      │
│                                                                   │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ EnhancedDynamoRepositoryIT extends BaseDynamoDbIT           │ │
│ │                                                             │ │
│ │ @BeforeEach                                                 │ │
│ │ void setup() {                                              │ │
│ │     table = createTable("test-table", Entity.class);        │ │
│ │     repository = new EnhancedDynamoRepository<>(table);     │ │
│ │ }                                                           │ │
│ │                                                             │ │
│ │ @Test                                                       │ │
│ │ void testSave() {                                           │ │
│ │     repository.save(entity);                                │ │
│ │     // Assert...                                            │ │
│ │ }                                                           │ │
│ └─────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```
