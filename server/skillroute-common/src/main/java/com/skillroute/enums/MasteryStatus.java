package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 掌握状态（wrong_question.mastery_status，03 §7）。连对 3 次自动流转。
 * 编号只追加不重排。
 */
@Getter
public enum MasteryStatus implements BaseEnum {

    WEAK(1, "薄弱"),
    MASTERED(2, "已掌握");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    MasteryStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static MasteryStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (MasteryStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的掌握状态编码: " + value);
    }
}
