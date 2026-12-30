package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 实验状态（experiment.status，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum ExperimentStatus implements BaseEnum {

    DRAFT(1, "草稿"),
    ACTIVE(2, "启用"),
    CLOSED(3, "已关闭");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    ExperimentStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ExperimentStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (ExperimentStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的实验状态编码: " + value);
    }
}
