package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI 辅助状态（ai_assist_task.status，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum AiAssistStatus implements BaseEnum {

    PENDING(1, "待处理"),
    CONFIRMED(2, "已确认"),
    REJECTED(3, "已驳回");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    AiAssistStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AiAssistStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (AiAssistStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的AI辅助状态编码: " + value);
    }
}
