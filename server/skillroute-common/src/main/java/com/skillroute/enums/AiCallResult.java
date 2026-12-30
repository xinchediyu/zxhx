package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI 调用结果（ai_call_log.result，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum AiCallResult implements BaseEnum {

    SUCCESS(1, "成功"),
    FAILURE(2, "失败"),
    TIMEOUT(3, "超时"),
    REJECTED(4, "拒绝执行"),
    MOCK(5, "Mock降级");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    AiCallResult(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AiCallResult of(Integer value) {
        if (value == null) {
            return null;
        }
        for (AiCallResult result : values()) {
            if (result.equalsValue(value)) {
                return result;
            }
        }
        throw new IllegalArgumentException("未知的AI调用结果编码: " + value);
    }
}
