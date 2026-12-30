package com.skillroute.config;

import com.skillroute.enums.BaseEnum;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.converter.ConverterFactory;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * GET 查询参数「数字 → 状态枚举」全局转换（04 数字口径）。
 * <p>
 * 请求体走 Jackson @JsonCreator，查询串走本转换器；两者都按枚举 value 解析，
 * 未知数字抛 IllegalArgumentException → BindException → 400（不静默放过）。
 */
@Configuration
public class BaseEnumConverterConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverterFactory(new StringToBaseEnumConverterFactory());
    }

    /** String → BaseEnum 实现类：按 value 循环匹配（与枚举 of() 同口径） */
    static class StringToBaseEnumConverterFactory implements ConverterFactory<String, BaseEnum> {

        @Override
        public <T extends BaseEnum> Converter<String, T> getConverter(Class<T> targetType) {
            return source -> {
                if (source == null || source.isEmpty()) {
                    return null;
                }
                int value;
                try {
                    value = Integer.parseInt(source.trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("参数必须为数字: " + source);
                }
                for (T constant : targetType.getEnumConstants()) {
                    if (constant.equalsValue(value)) {
                        return constant;
                    }
                }
                throw new IllegalArgumentException("未知的状态编码: " + value);
            };
        }
    }
}
