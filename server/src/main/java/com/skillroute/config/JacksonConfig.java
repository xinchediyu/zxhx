package com.skillroute.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * JSON 序列化口径（04 §1.2）：
 * 1. 字段名 snake_case（= 表字段名）；
 * 2. BIGINT id 序列化为字符串（防 JS 精度丢失，Q3）；
 * 3. 时间 ISO-8601 UTC 毫秒（2026-12-11T05:30:00.000Z，Q3/D7；存储值即 UTC，序列化补 Z）。
 */
@Configuration
public class JacksonConfig {

    /** UTC 毫秒格式：yyyy-MM-ddTHH:mm:ss.SSSZ */
    static final DateTimeFormatter UTC_MILLIS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    /**
     * Jackson 定制：全局 SNAKE_CASE（04 契约字段名）+ Long 序列化为字符串（前端精度安全）
     * + UTC 毫秒时间戳格式；契约特例字段用 @JsonProperty 钉住（如 fieldErrors）。
     *
     * @return Jackson 定制器
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jsonCustomizer() {
        return builder -> {
            builder.propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);

            SimpleModule module = new SimpleModule();
            // id / *_id BIGINT → 字符串
            module.addSerializer(Long.class, ToStringSerializer.instance);
            module.addSerializer(Long.TYPE, ToStringSerializer.instance);
            // 时间 → ISO-8601 UTC 毫秒
            module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(UTC_MILLIS));
            module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(UTC_MILLIS));
            builder.modules(module);
        };
    }
}
