# Mercury Service Commons
This repository will house the all the common sharable implementations of the ION project.

refer the [Release page] (https://github.com/inttra/mercury-services-commons/releases) for the latest version

Currently includes:
1. Commons.
2. Dynamodb Client.
3. Email Sender.

#### Dropwizard minor version upgrade  (v1.R.01.022)
1. Apache commons-text version upgrade to 1.15.0

#### Dropwizard minor version upgrade  (v1.R.01.021)
1. Dropwizard version Upgraded to 4.0.16
2. dropwizard-metrics-datadog version 4.0.16
3. local-dynamodb version 1.R.01.004
4. local-elasticsearch version 1.R.01.004

#### Site247 Monitoring - ION-13833 (v1.R.01.020)
1. Excluded external monitoring API from Authentication

#### OWASP Issuess - ION-12343 (v1.R.01.017)
1. ION-12343 Excluded HttpClient5 from Dropwizard (4.0.10) and added latest as an External Dependency. As the Owasp High Vulnerability issue with HttpClient5 as the lower version was used in Dropwizard 4.0.10.


#### OWASP Issuess - ION-12343 (v1.R.01.016)
1. ION-12343 Reverted dropwizard version from 4.0.13 to 4.0.10 as there were some issues with the logging in the latest version.

#### RUM Config API excluded from Authentication 
1. ION-12166 RUM Config API excluded from Authentication. - version(v1.R.01.015)

#### Cross-Origin Resource Sharing Policy ION-10716
1. Fixed the Cross-Origin Resource Sharing Policy Filter. - version(v1.R.01.014)

#### XSS-VALIDATON ION-10540 && ION-10604
1. ION-10604 - supports Empty Application/json payloads - version (v1.R.01.013) 
2. ION-10540 - supports Nested Html tags Removal - version (v1.R.01.012)


#### OWASP Issuess - ION-10375 & ION-10307 version(v1.R.01.011)
1. Upgarded the apache.poi.version FROM 5.2.3 to 5.3.0
2. upgarded the dropwizard version from 4.0.7 to 4.0.10
3. Added the custom TempFileCreationStrategy named the class as InttraTempFileCreationStrategy due to there is a code change in latest poi version which is not supporting excel creation. so, creating our own strategy.

#### Export - ION-10199 version(v1.R.01.010)
1. Added the address fields in the UserExport class


#### BugFix - ION-9667 (Manage Partners and Blacklist Emails) v1.R.01.006
#### Supports Array Payload in the POST/PUT API Requests .
1. Enhancement to version v1.R.01.003 . From 006 version can Validate the Array Payload for XSS validation .
2. Handled NPE for Empty Arrays .




#### Added e2Proxy support in AuthenticationFilter starting  v1.R.01.004
#### Supports Mandiant Fix on disclosing sensitive data starting  v1.R.01.004
# Supports.
1. e2Proxy Support and e2proxy iv-header validation added. No impact as long as e2proxtFlag is off. All Services should upgrade to this version.
2. Sensitive data like commitUsername,commitEmail,commitMessage and CommitDescription will be removed as part of this version.
3. Bug_fix for the Error Msg for XSS validation in Filter


#### Supports XSS Mandiat validation   v1.R.01.003

#Supports
1. Html tags will be replaced with a "" in the Json payload for POST/PUT methods. 
2. Patterns will be replaced with a "" in the Json Payload for POST/PUT methods.
3. Patterns will be checked for the GET methods and XSS Exceprion is expected for GET Methods .
	-- Details 
	1. Headers - checks for the GET Methods 
	2. Query Parameters - checks for the GET Methods 
	3. Payload(Json) - checks for the POST/PUT Methods 
	
	
#### Supports JDK17 starting  v1.R.01.001

#### Note: All 3 libraries are built and published are seperate artifacts using the same process and will most like have same release version. You also need to be connected to INTTRA VPN to access these artifacts   

# Supports.
#### What is Supported - Mercury Services Commons
1. Inttra Server → DropWizard Server Application
2. My Batis → For database connections.
3. Jest Client → for Elastic Search connections.
4. Datadog metrics → Metrics logging. (Custom Implementation)
5. Jaxb IMPL → Handling XML in REST
6. Guice -  Dependency Injection
7. Lombak → needs to be added
8. Jackson-dataformat-csv → Handling CSV
9. Mockito - Testing framework
10. Junit (5.*) 
11. SL4J – Logging 
12. Google Gauva - Google Helper 
13. Apache-poi → Excel Impl
14. RPS impl - Restricted party screening
15. Validators (Bean, Email, Enum, Account) - Custom bean validation
16. aws sdk (core, ssm, s3, sns, sqs)
17. cache-helper impl
18. messaging-helper impl
19. ConditionEvaluator

```
<!-- Add this dependency to your project pom.xml , you can exclude anything irrelavent-->
<dependency>
  <groupId>com.inttra.mercury</groupId>
  <artifactId>commons</artifactId>
  <version>${mercury.commons.version}</version>
  <exclusions>
    <exclusion>
      <groupId>io.searchbox</groupId>
      <artifactId>jest</artifactId>
    </exclusion>
  </exclusions>
</dependency>
```


#### What is Supported - Mercury Services DynamoDB client
18. Dynamo DB Maintainence (create, describe, update tables)
19. Dynamo DB Read/Write operations
20. Supports PartiSQL
21. aws sdk (dynamodb)

```
<!-- Add this dependency to your project pom.xml , you can exclude anything irrelavent-->
<dependency>
  <groupId>com.inttra.mercury</groupId>
  <artifactId>dynamo-client</artifactId>
  <version>${mercury.dynamodbclient.version}</version>
</dependency>
```

#### What is Supported - Mercury Services Email Sender
22. SES email Support
23. handlebars
24. aws sdk (ses)

```
<!-- Add this dependency to your project pom.xml , you can exclude anything irrelavent-->
<dependency>
  <groupId>com.inttra.mercury</groupId>
  <artifactId>email-sender</artifactId>
  <version>${mercury.emailsender.version}</version>
</dependency>
```

## Observability Metrics Reporting

This module provides an implementation for reporting application metrics to an external observability API endpoint. It includes:

- **ObservabilityMetricsReporter**: A Dropwizard `ScheduledReporter` that collects, filters, and sends metrics (gauges, counters, histograms, meters, timers) to a remote observability service. Filtering is supported via configurable include/exclude regex patterns.
- **ExternalServiceSSLClient**: A secure HTTP client that supports mutual TLS authentication using PEM-formatted certificate and private key strings. It uses the JVM's default truststore for server certificate validation, matching Node.js behavior.

### Key Features
- Secure metrics reporting over HTTPS with mTLS
- Flexible metric filtering
- Easy integration with Dropwizard MetricRegistry

### Usage
1. Configure `ObservabilityMetricsReporterConfig` with endpoint URL, client certificate/key, and filtering patterns.
2. Register `ObservabilityMetricsReporter` with your application's `MetricRegistry`.
3. Metrics will be periodically sent to the configured observability endpoint using `ExternalServiceSSLClient`.

### Commons v1.0.4-SNAPSHOT
Changes in this version are: 
1. Updated StorageClient::generatePresignedUrl to accept filename as a parameter.

### Commons v1.0.5-SNAPSHOT
Changes in this version are:
1. Content Disposition header in Presigned URL should be a query parameter and not a signed header.
2. S3Presigner is initialized once and re-used to generate presigned URLs so that it does not exhaust 
ECS Metadata service limits leading to credential resolution.

### Commons v1.0.6-SNAPSHOT
Changes in this version are:
1. table prefix regex is fixed to account for Inttra table names in DynamoDbClientConfig.
2. EmailClientFactory now has overloaded factory methods which takes in List<String> of templates

### Commons v1.0.7-SNAPSHOT
Changes in this version are:
1. Added export() method to DatabaseRepository
2. Fixed findAll(), save(Item), saveIfNotExists, buildSortKeyConditional methods in EnhancedDynamoRepository
3. Fixed factory method for createDefaultClient in DynamoRepositoryFactory
4. Added new reusable maven module: dynamo-integration-test for running Local DynamoDB Integration tests.
This uses AWS DynamoDBLocal 2.5.2 and needs Jetty12.x 

### Commons v1.0.8-SNAPSHOT
Changes in this version are:
1. EntityMapper is removed from repository implementations and factory
2. DefaultQuerySpec does not validate for tableName and partitionKeyName
3. EnhancedDynamoRepository::query does not validate for null for sortKeyName when preparing QueryConditional
4. factory methods updated to use TableSchema.fromBean(itemClass)
5. Repository implementations now use TableSchema for mapping to/from DynamoDbItem

### Commons v1.0.9-SNAPSHOT
Changes in this version are:
1. Overloaded findById(String id, boolean consistentRead) API added in DatabaseRepository
2. Implementations of the above findById API are added in EnhancedDynamoRepository, StandardDynamoRepository
3. DynamoDbAdminUtil's createTableIfNotExists() method updated to include a boolean sseEnabled flag
4. cloud-sdk-aws pom updated to have explicit Netty 4.1.122 version dependencies to avoid Netty CVE from 2.30.24 

### Commons v1.0.10-SNAPSHOT
Changes in this version are:
1. Added NullifyEmptyStringConverter to handle empty strings. 1.x API used to silently convert empty strings to nulls, 
while 2.x API does not. The converter will be used with @DynamoDbConvertedBy annotation on the bean fields to maintain the same behavior as before.
2. Updated the dynamo-integration-test module to use DynamoDBLocal version which uses Jetty 11.x compatible with 
the Jetty version used by Dropwizard 4.x. This was causing runtime issues in running Integration tests using this library.
3. Updated Integration tests of cloud-sdk-aws module to use the dynamo-integration-test module.
4. Deleted old DynamoDB Local jar files from the cloud-sdk-aws module which were used for running Integration tests and not needed
after integrating with the dynamo-integration-test module.

### Commons v1.0.11-SNAPSHOT
Changes in this version are:
1. Netty version updated to 4.1.124.Final to resolve HIGH OWASP vulnerability in cloud-sdk-aws module.
2. Exclude jackson-databind from DynamoDBLocal dependency and add dropwizard compatible jackson-databind version 
in dynamo-integration-test module.
3. Updated jackson-dataformat-csv version to 2.17.2 to match the version brought in by dropwizard-core:4.0.10
4. Update jackson-datatype-joda version to 2.17.2 to match the version brought in by dropwizard-core:4.0.10

### Commons v1.0.12-SNAPSHOT
Changes in this version are:
1. Updated DynamoDbTableCommand for easy subclassing and wrapper for Dynamo table, index, streaming and ttl creation
2. Fixed EntityTableMetadata to ensure proper ordering of KeySchema elements (HASH then RANGE)

### Commons v1.0.13-SNAPSHOT
Changes in this version are:
1. Refactored DynamoDbTableCommand for easy use by subclassing
2. Added BaseDynamoDbConfig as a ready to use drop in POJO for application config.yaml for 
with in-built toClientConfigBuilder() which will return the DynamoDbClientConfig.Builder for 
easy use by client applications
3. included test in the TABLE_PREFIX_PATTERN as many CVT tables have _test_ not _cvt_

### Commons v1.0.14-SNAPSHOT
Changes in this version are:
1. Updated DatabaseRepository to have update API with IgnoreNullsMode.SCALAR_ONLY. Handle Lists and Maps at the application level with @DynamoDbIgnoreNulls 
2. Relaxed the validation for @TTL as application entity fields can temporal types with proper @DynamoDbConvertedBy converters
3. Fixed the tablename logic in DynamoDbAdminCommand so that it considers the table name prefix correctly.

### Commons v1.0.15-SNAPSHOT
Changes in this version are:
1. Updated the name of the registered command in DynamoDbAdminCommand.java (ConfiguredCommand subclass) to dynamo-create. 
This now aligns with the command name being passed to a Docker script in Jenkins Build configuration.

### Commons v1.0.16-SNAPSHOT
1. fixed bug in EnhancdedDynamoRepository:findAll, added null check for lastEvaluatedKey in ScanResult

### Commons v1.0.17-SNAPSHOT
1. The fix it to handle critical Vunerability in Jersey client v3.0.16 
  - Update the DW dependency from 4.0.10 to 4.0.16
  - Updated all the jackson dependencies to 2.17.2 to 2.19.2 this is required because all the jackson dependencies should match the version from DW (transitively)

### Commons v1.0.18-SNAPSHOT
1. Updated EntityTableMetaData to handle Enum types (bug fix)
2. Updated EnhancedDynamoRepository::batchGetByIds() to process batch in chunks of 100 (DynamoDb batch item limit)
3. Updated BaseDynamoDbIT to accept GSI Attribute types during table creation
4. Updated DynamoDbAdminCommand and DynamoDbAdminUtil to handle for correct ProjectionTypes and ProvisionedThroughPut for GSI's
5. Added logging in DynamoDbAdminCommand and DynamoDbAdminUtil

### Commons v1.0.19-SNAPSHOT
1. Added LongEpochSecondAttributeConverter to handle long fields with TTL's 
2. Fixed SESEmailServiceImpl::buildEmailContent() to handle for non-null htmlBody and textBody as SES V2 Client expects.

### Commons v1.0.20-SNAPSHOT
1. Added protected Builder() in MetaData class for proper deserialization by Jackson
2. Added factory method for creating default MessagingClient<String> in MessagingClientFactory

### Commons v1.0.21-SNAPSHOT
1. Network dynamo tables have table prefix like inttra2_pr_network_services_
So allowed pr in the TABLE_PREFIX_PATTERN which now is "^(inttra2?|inttra)_(prod|pr|qa|int|test|cvt)_.*"

### Commons v1.0.22-SNAPSHOT

1. Fixed EnhancedDynamoRepository::convertToEnhancedKey() to preserve DynamoDB Number (N) type for numeric partition and sort keys.
Previously, the method extracted the key value as a String via extractKeyValue() and then passed it to Key.Builder.partitionValue(String),
which always created a String-typed (S) AttributeValue regardless of the original type. This caused "Type mismatch for key" errors
when using entities with numeric (Long, Integer, etc.) partition keys.
The fix passes the AttributeValue directly to Key.Builder.partitionValue(AttributeValue), preserving the original type information.
2. Added NumericKeyRepositoryIT integration test in cloud-sdk-aws to verify EnhancedDynamoRepository operations with Long partition keys.

### Commons v1.0.23-SNAPSHOT
This is the latest snapshot version of the commons module from the feature branch 'feature/ION-12310-commons-cloudsdk-refactoring'
This branch is not yet merged to the main branch.
This branch is used for the cloud sdk refactoring and to integrate the Inttra Applications with the latest cloudsdk libraries.
Once all the applications are migrated to the cloudsdk libraries, this branch will be merged to the main branch.

1. Removed Netty dependency and implementation from cloud-sdk-aws. It is not used by mercury-service applications.
---

