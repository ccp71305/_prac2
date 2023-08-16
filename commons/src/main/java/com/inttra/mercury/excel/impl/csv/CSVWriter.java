package com.inttra.mercury.excel.impl.csv;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.dataformat.csv.CsvGenerator;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.Writer;
import java.util.Collection;

/**
 * CSV Writer Implementation.
 *  - This implementation create CSV content and writes to - Writer*
 *  Note: CSV Inject should be handled using Custom Serialization - CSVStringBeanSerializer at the POJO
 */

@Slf4j
public class CSVWriter {

    private static final CsvMapper csvMapper = CsvMapper.csvBuilder()
            .configure(JsonGenerator.Feature.IGNORE_UNKNOWN, true)
            .configure(CsvGenerator.Feature.ALWAYS_QUOTE_STRINGS, true)
            .build();

    public static void writeToCSV(Writer writer,  Class<?> clazz, boolean writeHeaders, Collection<Object> objectCollection) throws IOException {
        CsvSchema schema = CsvSchema.builder()
                .addColumnsFrom(csvMapper.schemaFor(clazz))
                .build();
        ObjectWriter objectWriter = writeHeaders ? csvMapper.writerFor(clazz).with(schema.withHeader()) : csvMapper.writerFor(clazz).with(schema.withoutHeader());
        write(writer, objectWriter, objectCollection);
    }

    private static void write(Writer writer, ObjectWriter objectWriter, Collection<Object> objectCollection) throws IOException {
        objectWriter.writeValues(writer).writeAll(objectCollection);
        writer.flush();
    }
}
