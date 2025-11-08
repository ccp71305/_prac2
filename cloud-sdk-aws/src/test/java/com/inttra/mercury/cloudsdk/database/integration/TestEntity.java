package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDbField;
import com.inttra.mercury.cloudsdk.database.annotation.Table;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.converter.DateEpochSecondAttributeConverter;
import com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnoreNulls;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

@DynamoDbBean
@Table(name = "TestTable", readCapacity = 10, writeCapacity = 20)
public class TestEntity implements CompositeKey<String, String> {
    
    private String pk;
    private String sk;
    private Date createdAt;
    private OffsetDateTime offsetDateTime;
    
    @DynamoDbField("gsi_pk")
    private String gsiPk;
    
    @DynamoDbField("gsi_sk")
    private String gsiSk;
    
    private String data;
    
    private List<String> tags;
    
    private Map<String, String> attributes;
    
    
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
    public String getGsiPk() { 
        return gsiPk; 
    }
    
    public void setGsiPk(String gsiPk) {
        this.gsiPk = gsiPk;
    }
    
    @DynamoDbSecondarySortKey(indexNames = "GSI1")
    @DynamoDbAttribute("gsi_sk")
    public String getGsiSk() { 
        return gsiSk; 
    }
    
    public void setGsiSk(String gsiSk) {
        this.gsiSk = gsiSk;
    }
    
    @DynamoDbAttribute("data")
    public String getData() { 
        return data; 
    }
    
    public void setData(String data) { 
        this.data = data; 
    }
    
    @DynamoDbConvertedBy(DateEpochSecondAttributeConverter.class)
    public Date getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
    
    @DynamoDbConvertedBy(OffsetDateTimeTypeConverter.class)
    public OffsetDateTime getOffsetDateTime() {
        return offsetDateTime;
    }
    
    public void setOffsetDateTime(OffsetDateTime offsetDateTime) {
        this.offsetDateTime = offsetDateTime;
    }
    
    @DynamoDbIgnoreNulls
    @DynamoDbAttribute("tags")
    public List<String> getTags() {
        return tags;
    }
    
    public void setTags(List<String> tags) {
        this.tags = tags;
    }
    
    @DynamoDbIgnoreNulls
    @DynamoDbAttribute("attributes")
    public Map<String, String> getAttributes() {
        return attributes;
    }
    
    public void setAttributes(Map<String, String> attributes) {
        this.attributes = attributes;
    }
    
    public void setPk(String pk) {
        this.pk = pk;
    }
    
    public void setSk(String sk) {
        this.sk = sk;
    }
    
    @Override
    public boolean isValid() {
        return pk != null && !pk.isEmpty();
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
            && java.util.Objects.equals(offsetDateTime, that.offsetDateTime)
            && java.util.Objects.equals(tags, that.tags)
            && java.util.Objects.equals(attributes, that.attributes);
    }
    
    @Override
    public int hashCode() {
        return java.util.Objects.hash(pk, sk, data, createdAt, offsetDateTime, tags, attributes);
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
            ", tags=" + tags +
            ", attributes=" + attributes +
            '}';
    }
}