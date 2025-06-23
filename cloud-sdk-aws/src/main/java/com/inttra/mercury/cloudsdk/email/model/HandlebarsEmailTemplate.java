package com.inttra.mercury.cloudsdk.email.model;

import com.github.jknack.handlebars.EscapingStrategy;
import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Options;
import com.github.jknack.handlebars.Template;
import com.github.jknack.handlebars.cache.ConcurrentMapTemplateCache;
import com.github.jknack.handlebars.helper.EachHelper;
import com.github.jknack.handlebars.helper.StringHelpers;
import com.google.common.base.Objects;
import lombok.Builder;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;

import static java.util.stream.Collectors.joining;

/**
 * Represents a Handlebars-based email template.
 *
 * <p>This class encapsulates the structure and functionality of an email template
 * using the Handlebars templating engine. It provides support for compiling and rendering
 * email templates for various parts of an email, including the source, subject, HTML content,
 * and plain text content.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Uses Handlebars for template compilation and rendering.</li>
 *   <li>Supports custom helpers for advanced template processing.</li>
 *   <li>Validates required template elements during construction.</li>
 *   <li>Provides flexibility for both HTML and plain text email content.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * HandlebarsEmailTemplate emailTemplate = HandlebarsEmailTemplate.builder()
 *     .templateName("WelcomeTemplate")
 *     .sourceTemplateExpression("example@example.com")
 *     .subjectTemplateExpression("Welcome to our service!")
 *     .contentHtmlTemplateExpression("<h1>Welcome!</h1>")
 *     .contentTextTemplateExpression("Welcome to our service!")
 *     .build();
 * </pre>
 */
@Slf4j
@Value
public class HandlebarsEmailTemplate {

    private final Handlebars HANDLEBARS = new Handlebars()
        .with(new ConcurrentMapTemplateCache())
        .with(EscapingStrategy.NOOP);

    private String templateName;

    private Template source;
    private Template subject;
    private Template contentHtml;
    private Template contentText;

    @Builder
    public HandlebarsEmailTemplate(
        String templateName,
        String sourceTemplateExpression,
        String subjectTemplateExpression,
        String contentHtmlTemplateExpression,
        String contentTextTemplateExpression) throws IOException {

        if (templateName == null || sourceTemplateExpression == null
            || subjectTemplateExpression == null) {
            throw new IllegalArgumentException("Aws Templates elements required");
        }

        if (contentTextTemplateExpression == null && contentHtmlTemplateExpression == null)  {
            throw new IllegalArgumentException("Aws Templates elements required");
        }

        this.templateName = templateName;
        this.source = HANDLEBARS.compileInline(sourceTemplateExpression);
        this.subject = HANDLEBARS.compileInline(subjectTemplateExpression);

        if (contentTextTemplateExpression != null) {
            this.contentText = HANDLEBARS.compileInline(contentTextTemplateExpression);
        } else {
            this.contentText = null;
        }
        if (contentHtmlTemplateExpression != null) {
            this.contentHtml = HANDLEBARS.compileInline(contentHtmlTemplateExpression);
        } else {
            this.contentHtml = null;
        }

        HANDLEBARS.registerHelpers(StringHelpers.class);
        HANDLEBARS.registerHelpers(EachHelper.class); // Added Each helper
        HANDLEBARS.registerHelpers(new HandlebarsSelfDefinedExpressionHelpers());
    }

    public static class HandlebarsSelfDefinedExpressionHelpers {

        public CharSequence equals(Object obj1, Options options) throws IOException {
            Object obj2 = options.param(0);
            if (obj2 != null && obj2.getClass().isEnum()) {
                Enum<?> e = (Enum) obj2;
                return Objects.equal(obj1, e.name()) ? options.fn() : options.inverse();
            } else {
                return Objects.equal(obj1, obj2) ? options.fn() : options.inverse();
            }
        }

        public CharSequence isNotEmpty(Object obj, Options options) throws IOException {
            if (obj != null && obj instanceof Collection) {
                Collection collection = (Collection) obj;
                return !collection.isEmpty() ? options.fn() : options.inverse();
            } else if (obj != null && obj instanceof Map) {
                Map map = (Map) obj;
                return !map.isEmpty() ? options.fn() : options.inverse();
            } else {
                return options.inverse();
            }
        }

        public CharSequence formatLocalDateTime(String inputFormat, Options options) throws IOException {
            try {
                Object obj1 = options.param(0);
                if (obj1 != null && obj1 instanceof LocalDateTime) {
                    LocalDateTime localDateTime = (LocalDateTime) obj1;
                    return localDateTime.format(DateTimeFormatter.ofPattern(inputFormat));
                }
            } catch (Exception e) {
                log.warn("Not able to format date", e);
            }
            return options.inverse();
        }

        public CharSequence formatDouble(Object value) throws IOException {
            try {
                if (value != null && Double.class.isAssignableFrom(value.getClass())) {
                    Double val = (Double) value;
                    NumberFormat format = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
                    // set maximum digits of fraction part - takes minimum of provided value and 15
                    format.setMaximumFractionDigits(15);
                    return format.format(val);
                } else {
                    return value.toString();
                }
            } catch (Exception e) {
                log.warn("Not able to format double", e);
            }
            return "";
        }


        public CharSequence xif(String operator, Options options) throws IOException {
            if ("or".equals(operator)) {
                for (Object obj : options.params) {
                    if (obj != null) {
                        if (Boolean.class.isAssignableFrom(obj.getClass())) {
                            if ((Boolean) obj) {
                                return options.fn();
                            }
                        } else {
                            return options.fn();
                        }
                    }
                }
                return options.inverse();
            }
            return options.inverse();
        }

        public CharSequence joinMultiString(String delimiter, Options options) throws IOException {
            return Arrays.stream(options.params)
                .filter(java.util.Objects::nonNull)
                .map(Object::toString)
                .collect(joining(delimiter));
        }

        public CharSequence concat(String label, Options options) throws IOException {
            if (options.params[0] != null) {
                return label + options.params[0];
            }
            return null;
        }

        public CharSequence increment(String value) throws IOException {
            return String.valueOf((Integer.parseInt(value)+1));
        }

        public CharSequence counter(String start) throws IOException {
            return start;
        }

        public CharSequence notEquals(Object obj1, Options options) throws IOException {
            Object obj2 = options.param(0);
            if (obj2 != null && obj2.getClass().isEnum()) {
                Enum<?> e = (Enum) obj2;
                return !Objects.equal(obj1, e.name()) ? options.fn() : options.inverse();
            } else {
                return !Objects.equal(obj1, obj2) ? options.fn() : options.inverse();
            }
        }

        public CharSequence equalsEither(Object val1,Object val2, Options options) throws IOException {
            Object obj2 = options.param(0);
            if (obj2 != null && obj2.getClass().isEnum()) {
                Enum<?> e = (Enum) obj2;
                return (Objects.equal(val1, e.name()) || Objects.equal(val2, e.name())) ? options.fn() : options.inverse();
            } else {
                return (Objects.equal(val1, obj2) || Objects.equal(val2, obj2)) ? options.fn() : options.inverse();
            }
        }
    }
}