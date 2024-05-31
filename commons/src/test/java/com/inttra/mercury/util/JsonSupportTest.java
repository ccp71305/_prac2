package com.inttra.mercury.util;

import junit.framework.TestCase;
import org.junit.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static com.inttra.mercury.util.DateConstants.DEFAULT_DATE_FORMATTER;

public class JsonSupportTest {

    @Test
    public void testFromJson() {
        String json = "\"2024-06-14T12:57:27\"";
        LocalDateTime dateTime = JsonSupport.fromJson(json, LocalDateTime.class);
        System.out.println(dateTime);
    }

    @Test
    public void  test2()  {
         DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SS");
        System.out.println(LocalDateTime.now().format(f));

        DateTimeFormatter  s =  DateTimeFormatter.ofPattern("uuuuMMddHHmmss");
        System.out.println(LocalDateTime.parse("20240610134312",  s));


    }
}