package com.lab.config;

import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.format.DateTimeFormatter;

/**
 * 统一 JSON 里的时间格式。
 *
 * <p>{@code spring.jackson.date-format} 只作用于 {@link java.util.Date} / {@link java.util.Calendar}，
 * 对 {@link java.time.LocalDateTime} 无效——所以原先 {@code dueAt}、{@code createdAt} 这些字段被 Jackson
 * 默认序列化成 {@code 2026-11-27T22:59:41}（带 T，可能还带纳秒），前端直接展示会出现 {@code T}，
 * 用 {@code new Date(...)} 解析在部分浏览器里还是 Invalid Date。</p>
 *
 * <p>这里显式为 java.time 类型注册序列化/反序列化器，让接口输出与 application.yml 里声明的格式一致。
 * 同时保留 ISO 反序列化能力（Jackson 的 LocalDateTimeDeserializer 只按一种格式解析，因此前后端约定
 * 统一使用 {@code yyyy-MM-dd HH:mm:ss}）。</p>
 */
@Configuration
public class JacksonConfig {

    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer javaTimeFormatCustomizer() {
        DateTimeFormatter dateTime = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);
        DateTimeFormatter date = DateTimeFormatter.ofPattern(DATE_PATTERN);
        return builder -> builder
                .serializers(new LocalDateTimeSerializer(dateTime), new LocalDateSerializer(date))
                .deserializers(new LocalDateTimeDeserializer(dateTime), new LocalDateDeserializer(date));
    }
}
