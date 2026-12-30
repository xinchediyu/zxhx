package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 在学状态（student_route_rel，03 §7）。退出仅置状态、进度保留。
 * 编号只追加不重排。
 */
@Getter
public enum RouteJoinStatus implements BaseEnum {

    JOINED(1, "在学"),
    EXITED(2, "已退出");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    RouteJoinStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static RouteJoinStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (RouteJoinStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的在学状态编码: " + value);
    }
}
