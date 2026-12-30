package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 申诉状态（appeal.status，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum AppealStatus implements BaseEnum {

    PENDING(1, "待复核"),
    REVIEWED(2, "已复核");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    AppealStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AppealStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (AppealStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的申诉状态编码: " + value);
    }
}
