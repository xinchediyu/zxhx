package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 启用状态（student/sys_user/sys_role/sys_menu/ai_score_dimension/eval_set 共用，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum EnableStatus implements BaseEnum {

    ACTIVE(1, "正常"),
    DISABLED(2, "禁用");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    EnableStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static EnableStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (EnableStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的启用状态编码: " + value);
    }
}
