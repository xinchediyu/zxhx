package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 申诉结果（appeal.review_result，可空，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum AppealResult implements BaseEnum {

    MAINTAINED(1, "维持"),
    RESCORED(2, "已改分");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    AppealResult(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AppealResult of(Integer value) {
        if (value == null) {
            return null;
        }
        for (AppealResult result : values()) {
            if (result.equalsValue(value)) {
                return result;
            }
        }
        throw new IllegalArgumentException("未知的申诉结果编码: " + value);
    }
}
