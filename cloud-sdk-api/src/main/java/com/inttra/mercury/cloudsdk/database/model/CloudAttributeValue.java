package com.inttra.mercury.cloudsdk.database.model;

import lombok.Getter;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Represents an immutable wrapper for various types of attribute values used in cloud operations.
 * This class provides type-safe construction of attribute values through static factory methods.
 *
 * <p>Supported value types include:
 * <ul>
 *     <li>String values</li>
 *     <li>Numeric values (any subclass of {@link Number})</li>
 *     <li>Boolean values</li>
 *     <li>Lists of {@code CloudAttributeValue}</li>
 *     <li>Maps with String keys and {@code CloudAttributeValue} values</li>
 * </ul>
 *
 * <p>All values are validated during construction to ensure they are non-null.
 * The class is designed to be immutable to ensure thread-safety and prevent modification
 * after creation.
 *
 * <p>Example usage:
 * <pre>
 * CloudAttributeValue stringValue = CloudAttributeValue.ofString("example");
 * CloudAttributeValue numberValue = CloudAttributeValue.ofNumber(42);
 * CloudAttributeValue booleanValue = CloudAttributeValue.ofBoolean(true);
 * </pre>
 *
 * @see #ofString(String)
 * @see #ofNumber(Number)
 * @see #ofBoolean(Boolean)
 * @see #ofList(List)
 * @see #ofMap(Map)
 * @see #ofObject(Object)
 */
@Getter
public final class CloudAttributeValue {
    private final Object value;
    
    private CloudAttributeValue(Object value) {
        this.value = value;
    }
    
    public static CloudAttributeValue ofString(String s) {
        if (s == null) {
            throw new IllegalArgumentException("String value cannot be null");
        }
        return new CloudAttributeValue(s);
    }
    
    public static CloudAttributeValue ofNumber(Number n) {
        if (n == null) {
            throw new IllegalArgumentException("Number value cannot be null");
        }
        return new CloudAttributeValue(n);
    }
    
    public static CloudAttributeValue ofBoolean(Boolean b) {
        if (b == null) {
            throw new IllegalArgumentException("Boolean value cannot be null");
        }
        return new CloudAttributeValue(b);
    }
    
    public static CloudAttributeValue ofList(List<CloudAttributeValue> list) {
        if (list == null) {
            throw new IllegalArgumentException("List value cannot be null");
        }
        return new CloudAttributeValue(list);
    }
    
    public static CloudAttributeValue ofMap(Map<String, CloudAttributeValue> map) {
        if (map == null) {
            throw new IllegalArgumentException("Map value cannot be null");
        }
        return new CloudAttributeValue(map);
    }
    
    /**
     * Creates a CloudAttributeValue from a {@link Date}, storing it as epoch seconds.
     *
     * @param date the date to convert; must not be null
     * @return a CloudAttributeValue representing the epoch seconds
     * @throws IllegalArgumentException if date is null
     * @since 1.0
     */
    public static CloudAttributeValue ofDate(final Date date) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        final long epochSeconds = date.getTime() / 1000;
        return ofNumber(epochSeconds);
    }
    
    /**
     * Creates a {@link CloudAttributeValue} instance based on the type of the provided value.
     *
     * <p>This method supports the following types:
     * <ul>
     *     <li>String - creates an instance using {@link CloudAttributeValue#ofString(String)}</li>
     *     <li>Number - creates an instance using {@link CloudAttributeValue#ofNumber(Number)}</li>
     *     <li>Boolean - creates an instance using {@link CloudAttributeValue#ofBoolean(Boolean)}</li>
     *     <li>List&lt;CloudAttributeValue&gt; - creates an instance using {@link CloudAttributeValue#ofList(List)}</li>
     *     <li>Map&lt;String, CloudAttributeValue&gt; - creates an instance using {@link CloudAttributeValue#ofMap(Map)}</li>
     * </ul>
     *
     * @param value the input value to be wrapped as a {@link CloudAttributeValue}. 
     *              It must be of one of the supported types or otherwise an exception is thrown.
     * @return an instance of {@link CloudAttributeValue} corresponding to the type of the input value.
     * @throws IllegalArgumentException if the provided value is null or of an unsupported type.
     */
    public static CloudAttributeValue ofObject(Object value) {
        if (value == null) {
            throw new IllegalArgumentException("Unsupported value type for CloudAttributeValue: null");
        }
        if (value instanceof String) {
            return CloudAttributeValue.ofString((String) value);
        } else if (value instanceof Number) {
            return CloudAttributeValue.ofNumber((Number) value);
        } else if (value instanceof Boolean) {
            return CloudAttributeValue.ofBoolean((Boolean) value);
        } else if (value instanceof List) {
            @SuppressWarnings("unchecked")
            List<CloudAttributeValue> list = (List<CloudAttributeValue>) value;
            return CloudAttributeValue.ofList(list);
        } else if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, CloudAttributeValue> map = (Map<String, CloudAttributeValue>) value;
            return CloudAttributeValue.ofMap(map);
        } else if (value instanceof Date) {
            // Convert Date to epoch seconds (long)
            long epochSeconds = ((Date) value).getTime() / 1000;
            return CloudAttributeValue.ofNumber(epochSeconds);
        } else if (value instanceof OffsetDateTime) {
            // Convert OffsetDateTime to ISO-8601 string
            return CloudAttributeValue.ofString(((OffsetDateTime) value).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        } else {
            throw new IllegalArgumentException("Unsupported value type for CloudAttributeValue: " +
                value.getClass());
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CloudAttributeValue)) return false;
        CloudAttributeValue that = (CloudAttributeValue) o;
        return Objects.equals(value, that.value);
    }
    
    @Override
    public int hashCode() {
        return value == null ? 0 : value.hashCode();
    }
    
    @Override
    public String toString() {
        if (value instanceof String) {
            return "\"" + value + "\"";
        } else if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (map.isEmpty()) {
                return "{}";
            }
            StringBuilder sb = new StringBuilder("{");
            map.forEach((k, v) -> {
                if (sb.length() > 1) {
                    sb.append(", ");
                }
                sb.append("\"").append(k).append("\"=").append(v);
            });
            sb.append("}");
            return sb.toString();
        }
        return String.valueOf(value);
    }
}
