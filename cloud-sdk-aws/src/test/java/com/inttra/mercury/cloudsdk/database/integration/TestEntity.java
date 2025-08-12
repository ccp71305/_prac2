package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDbField;
import com.inttra.mercury.cloudsdk.database.annotation.Table;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.converter.DateEpochSecondAttributeConverter;
import com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverter;
import lombok.Getter;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.time.OffsetDateTime;
import java.util.Date;

@Setter
@DynamoDbBean
@Table(name = "TestTable", readCapacity = 10, writeCapacity = 20)
public class TestEntity implements CompositeKey<String, String> {
    
    private String pk;
    private String sk;
    private Date createdAt;
    private OffsetDateTime offsetDateTime;
    
    @Getter
    @DynamoDbField("gsi_pk")
    private String gsiPk;
    @Getter
    @DynamoDbField("gsi_sk")
    private String gsiSk;
    @Getter
    private String data;
    
    
    @Override
    @DynamoDbPartitionKey
    @DynamoDbAttribute("pk")
    public String getPartitionKey() {
        if (pk == null) {
            throw new IllegalStateException("Partition key cannot be null");
        }
        return pk;
    }
    
    @Override
    @DynamoDbSortKey
    @DynamoDbAttribute("sk")
    public String getSortKey() {
        return sk;
    }
    
    public void setPartitionKey(String pk) {
        this.pk = pk;
    }
    
    public void setSortKey(String sk) {
        this.sk = sk;
    }
    
    @DynamoDbSecondaryPartitionKey(indexNames = "GSI1")
    @DynamoDbAttribute("gsi_pk")
    public String getGsiPk() { return gsiPk; }
    
    @DynamoDbSecondarySortKey(indexNames = "GSI1")
    @DynamoDbAttribute("gsi_sk")
    public String getGsiSk() { return gsiSk; }
    
    @Override
    public boolean isValid() {
        return pk != null && !pk.isEmpty();
    }
    
    // Add the converter annotation to the getter method
    @DynamoDbConvertedBy(DateEpochSecondAttributeConverter.class)
    public Date getCreatedAt() {
        return createdAt;
    }
    
    @DynamoDbConvertedBy(OffsetDateTimeTypeConverter.class)
    public OffsetDateTime getOffsetDateTime() {
        return offsetDateTime;
    }
   
    public TestEntity() {
        this(null, null, null, null, null);
    }
    
    public TestEntity(String pk, String sk, String data) {
        this(pk, sk, data, null, null);
    }
    
    public TestEntity(String pk, String sk, String data, Date createdAt, OffsetDateTime offsetDateTime) {
        setPk(pk);
        this.sk = sk;
        this.data = data;
        this.createdAt = createdAt;
        this.offsetDateTime = offsetDateTime;
    }
    
    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final TestEntity that = (TestEntity) o;
        return java.util.Objects.equals(pk, that.pk)
            && java.util.Objects.equals(sk, that.sk)
            && java.util.Objects.equals(data, that.data)
            && java.util.Objects.equals(createdAt, that.createdAt)
            && java.util.Objects.equals(offsetDateTime, that.offsetDateTime);
    }
    
    @Override
    public int hashCode() {
        return java.util.Objects.hash(pk, sk, data, createdAt, offsetDateTime);
    }
    
    @Override
    public String toString() {
        return "TestEntity{" +
            "pk='" + pk + '\'' +
            ", sk='" + sk + '\'' +
            ", data='" + data + '\'' +
            ", gsiPk='" + gsiPk + '\'' +
            ", gsiSk='" + gsiSk + '\'' +
            ", createdAt=" + createdAt +
            ", offsetDateTime=" + offsetDateTime +
            '}';
    }
}