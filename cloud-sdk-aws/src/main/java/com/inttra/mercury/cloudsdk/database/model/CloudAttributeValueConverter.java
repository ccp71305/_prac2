package com.inttra.mercury.cloudsdk.database.model;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Utility class for converting between AWS DynamoDB AttributeValue and CloudAttributeValue.
 * This class provides methods to convert data types between AWS SDK's AttributeValue and
 * internal CloudAttributeValue representation.
 * 
 * <p>The supported data type conversions include:
 * <ul>
 *   <li>String values</li>
 *   <li>Numeric values</li>
 *   <li>Boolean values</li>
 *   <li>Lists of CloudAttributeValues</li>
 *   <li>Maps with String keys and CloudAttributeValue values</li>
 * </ul>
 *
 * <p>This class cannot be instantiated as it only contains static utility methods.
 *
 * @see software.amazon.awssdk.services.dynamodb.model.AttributeValue
 * @see CloudAttributeValue
 */
public final class CloudAttributeValueConverter {
    private CloudAttributeValueConverter() {}
    
    /**
     * Converts a CloudAttributeValue object to an AWS SDK AttributeValue object.
     * 
     * This method handles conversion of different value types:
     * - null values (returns null map)
     * - String values
     * - Number values
     * - Boolean values
     * - List of CloudAttributeValue objects
     * - Map with String keys and CloudAttributeValue values
     *
     * @param cav The CloudAttributeValue object to convert. Must not be null.
     * @return An AWS SDK AttributeValue object representing the converted value
     * @throws IllegalArgumentException if:
     *         - input CloudAttributeValue is null
     *         - List contains non-CloudAttributeValue elements
     *         - Map contains non-String keys
     *         - Map contains non-CloudAttributeValue values
     *         - Value type is not supported
     */
    public static AttributeValue toAws(CloudAttributeValue cav) {
        
        if (cav == null) {
            throw new IllegalArgumentException("CloudAttributeValue cannot be null");
        }
        
        Object v = cav.getValue();
        
        if (v == null) {
            return AttributeValue.builder().m(null).build(); // Return null map for map type
        }
        if (v instanceof String) {
            return AttributeValue.builder().s((String) v).build();
        } else if (v instanceof Number) {
            return AttributeValue.builder().n(v.toString()).build();
        } else if (v instanceof Boolean) {
            return AttributeValue.builder().bool((Boolean) v).build();
        } else if (v instanceof List<?> rawList) {
            if (rawList.stream().allMatch(item -> item instanceof CloudAttributeValue)) {
                return AttributeValue.builder()
                    .l(rawList.stream()
                        .map(item -> (CloudAttributeValue) item)
                        .map(CloudAttributeValueConverter::toAws)
                        .toList())
                    .build();
            } else {
                throw new IllegalArgumentException("All elements in the list must be CloudAttributeValue");
            }
        } else if (v instanceof Map<?, ?> rawMap) {
            if (rawMap.keySet().stream().allMatch(key -> key instanceof String) && 
            rawMap.values().stream().allMatch(value -> value instanceof CloudAttributeValue)) {
                return AttributeValue.builder()
                    .m(rawMap.entrySet().stream()
                        .collect(Collectors.toMap(
                            entry -> (String) entry.getKey(),
                            entry -> toAws((CloudAttributeValue) entry.getValue())
                        )))
                    .build();
            } else {
                if (!rawMap.keySet().stream().allMatch(key -> key instanceof String)) {
                    throw new IllegalArgumentException("All keys must be String");
                }
                if (!rawMap.values().stream().allMatch(value -> value instanceof CloudAttributeValue)) {
                    throw new IllegalArgumentException("All values must be CloudAttributeValue");
                }
            }
        }
        throw new IllegalArgumentException("Unsupported CloudAttributeValue type: " + v.getClass());
    }
    
    /**
     * Converts an AWS AttributeValue to a CloudAttributeValue.
     * 
     * This method handles the conversion of different AWS AttributeValue types:
     * - Map (M): Converts each entry recursively and maintains the map structure
     * - String (S): Converts to a string value without quotes
     * - Number (N): Converts to a BigDecimal
     * - Boolean (BOOL): Converts to a boolean value
     * - List (L): Converts each element recursively and maintains the list structure
     *
     * @param awsValue The AWS AttributeValue to convert
     * @return A CloudAttributeValue representing the converted AWS AttributeValue
     * @throws IllegalArgumentException if the AWS AttributeValue type is not supported
     */
    public static CloudAttributeValue fromAws(AttributeValue awsValue) {
        if (awsValue.type() == AttributeValue.Type.M) {
            Map<String, CloudAttributeValue> convertedMap = new HashMap<>();  // Using HashMap instead of LinkedHashMap
            Map<String, AttributeValue> sourceMap = awsValue.m();
            
            for (Map.Entry<String, AttributeValue> entry : sourceMap.entrySet()) {
                CloudAttributeValue converted = fromAws(entry.getValue());
                // If this is a string value, store it without quotes as the toString() method will handle quoting
                if (converted.getValue() instanceof String) {
                    convertedMap.put(entry.getKey(), CloudAttributeValue.ofString((String) converted.getValue()));
                } else {
                    convertedMap.put(entry.getKey(), converted);
                }
            }
            return CloudAttributeValue.ofMap(convertedMap);
        } else if (awsValue.type() == AttributeValue.Type.S) {
            // Store the string value without quotes
            return CloudAttributeValue.ofString(awsValue.s());
        } else if (awsValue.type() == AttributeValue.Type.N) {
            return CloudAttributeValue.ofNumber(new BigDecimal(awsValue.n()));
        } else if (awsValue.type() == AttributeValue.Type.BOOL) {
            return CloudAttributeValue.ofBoolean(awsValue.bool());
        } else if (awsValue.type() == AttributeValue.Type.L) {
            List<CloudAttributeValue> list = awsValue.l().stream()
                .map(CloudAttributeValueConverter::fromAws)
                .collect(Collectors.toList());
            return CloudAttributeValue.ofList(list);
        }
        
        throw new IllegalArgumentException("Unsupported AttributeValue type: " + awsValue.type());
    }
    
    /**
     * Converts an AWS DynamoDB AttributeValue map to a CloudAttributeValue map.
     *
     * @param awsMap the map of attribute names to AWS AttributeValue objects to convert
     * @return a new map containing the same keys mapped to converted CloudAttributeValue objects
     * @throws IllegalArgumentException if any AWS AttributeValue cannot be converted
     */
    public static Map<String, CloudAttributeValue> fromAwsMap(Map<String, AttributeValue> awsMap) {
        return awsMap.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> fromAws(entry.getValue())
            ));
    }    
}
