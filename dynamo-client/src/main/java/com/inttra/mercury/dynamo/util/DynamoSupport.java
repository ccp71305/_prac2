package com.inttra.mercury.dynamo.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

@Slf4j
@Singleton
public class DynamoSupport {
    // Separator between class name and JSON String
    private static final String COLON = ":";

    // Separator between array length of JSON String (as byte array) and converted JSON string
    private static final String PIPE = "|";

    // Pattern matching
    private static final String STARTS_WITH_NUMBER = "^\\d+.*";
    private static final Pattern PIPE_PATTERN = Pattern.compile(Pattern.quote(PIPE));
    private static final Pattern COLON_PATTERN = Pattern.compile(COLON);

    // Max Size for a DynamoDB attribute is 400KB.
    // Setting limit to 300KB
    private static final long MAX_DYNAMO_ATTRIBUTE_SIZE = 1024 * 300;

    // Object mapper
    private static final ObjectMapper OBJECT_NAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final GZip gZip = new GZip();

    /**
     * Convert an object of type T to a string
     *
     * There are two formats for the string
     *      - Class name : JSON representation of T
     *      Example: java.util.ArrayList:["a","b"]
     *
     *      - Length of JSON representation of T as byte array | Class Name : Base 64 encoded, GZIP compressed JSON representation of T
     *      Example: 36000001|java.util.ArrayList:H4sIAAAAAAAAACvNS87PLShKLS5OTVEozi8tSk5VSEksSQQACgvQexgAAAA=
     *
     * First convert the object of type T to a JSON string
     * If the JSON string <= MAX_DYNAMO_ATTRIBUTE_SIZE, then use the first format
     *      - Class name : JSON representation of T
     *      Example: java.util.ArrayList:["a","b"]
     *
     * If the JSON string > MAX_DYNAMO_ATTRIBUTE_SIZE, then use the second format
     *      - Length of JSON representation of T as byte array | Class Name : Base 64 encoded, GZIP compressed JSON representation of T
     *      Example: 36000001|java.util.ArrayList:H4sIAAAAAAAAACvNS87PLShKLS5OTVEozi8tSk5VSEksSQQACgvQexgAAAA=
     *
     * @see #stringToObject - Converting formatted string to an Object
     *
     * @param sourceObject Object of type T
     * @param <T> Type to be converted into a string
     * @return String containing a JSON representation of source object
     */
    public <T> String objectToString(T sourceObject) {
        if (sourceObject == null) {
            return null;
        }
        String arrayLength = "";
        String arrayLengthSeparator = "";
        try {
            String jsonData = OBJECT_NAPPER.writeValueAsString(sourceObject);
            byte[] objectAsBytes = jsonData.getBytes(StandardCharsets.UTF_8);
            if (objectAsBytes.length > MAX_DYNAMO_ATTRIBUTE_SIZE) {
                byte[] compressedArray = gZip.compress(objectAsBytes);
                arrayLength = String.valueOf(objectAsBytes.length);
                arrayLengthSeparator = PIPE;
                jsonData = base64Encode(compressedArray);
            }

            return String.format("%s%s%s%s%s",
                    arrayLength,
                    arrayLengthSeparator,
                    sourceObject.getClass().getName(),
                    COLON,
                    jsonData);

        } catch (IOException e) {
            throw new DynamoSupportException("Error converting input Object to String", e);
        }
    }

    /**
     * Convert formatted input string into an object of type T
     *
     * Input string must be in one of the two formats below:
     *      - Class name : JSON representation of T
     *      Example: java.util.ArrayList:["a","b"]
     *
     *      - JSON representation of T as byte array Length | Class Name : Base 64 encoded, GZIP compressed JSON representation of T
     *      Example: 36000001|java.util.ArrayList:H4sIAAAAAAAAACvNS87PLShKLS5OTVEozi8tSk5VSEksSQQACgvQexgAAAA=
     *
     * @see #objectToString - Converting an Object to a formatted string
     *
     * @param objectAsString Input string containing a JSON representation of an object of type T
     * @param <T> Type of object to be returned
     * @return Object of type T
     */
    public <T> T stringToObject(String objectAsString) {
        String[] dataArray = null;
        try {
            dataArray = splitStringToParts(objectAsString);
            if (dataArray == null) {
                return null;
            } else if (dataArray.length != 2) {
                throw new DynamoSupportException(String.format("Input string could not be split into two element array. Found %d for input %s", dataArray.length, objectAsString));
            }
            Class<T> clazz = (Class<T>) Class.forName(dataArray[0]);
            return (T) OBJECT_NAPPER.readValue(dataArray[1], clazz);
        } catch (IOException ioe) {
            throw new DynamoSupportException(String.format("Could not convert String source to object due to: %s, with input %s", ioe.getMessage(), dataArray[1]), ioe);
        } catch (ClassNotFoundException e) {
            throw new DynamoSupportException(String.format("Could not find Class type for given input value '%s'", dataArray[0]), e);
        }
    }

    private String[] splitStringToParts(String objectAsString) throws IOException {
        if (objectAsString == null || objectAsString.length() == 0) {
            return null;
        }
        String[] dataArray;
        if (objectAsString.matches(STARTS_WITH_NUMBER)) {
            String[] compressedParts = PIPE_PATTERN.split(objectAsString, 2);
            if (compressedParts.length != 2) {
                throw new DynamoSupportException(String.format("Expected 2 elements with compressed input but found %d, for input %s", compressedParts.length, objectAsString));
            }
            dataArray = COLON_PATTERN.split(compressedParts[1], 2);
            if (dataArray.length == 2) {
                dataArray[1] = decodeAndDecompress(dataArray[1]);
            }
        } else {
            dataArray = COLON_PATTERN.split(objectAsString, 2);
        }
        return dataArray;
    }

    private String decodeAndDecompress(String encodedAndCompressedData) throws IOException {
        byte[] tmpCompressedByteArray = base64Decode(encodedAndCompressedData);
        if (tmpCompressedByteArray == null || tmpCompressedByteArray.length == 0) {
            throw new DynamoSupportException("Input is not Base64 encoded. Could not decode");
        }
        byte[] tmpDecompressedByteArray = gZip.decompress(tmpCompressedByteArray);
        if (tmpDecompressedByteArray == null || tmpDecompressedByteArray.length == 0) {
            throw new DynamoSupportException("Input is not a GZIP compressed. Could not decompress");
        }
        return new String(tmpDecompressedByteArray, StandardCharsets.UTF_8);
    }

    private String base64Encode(byte[] sourceArray) {
        return Base64.getEncoder().encodeToString(sourceArray);
    }

    private byte[] base64Decode(String encodedValue) {
        return Base64.getDecoder().decode(encodedValue);
    }

}

