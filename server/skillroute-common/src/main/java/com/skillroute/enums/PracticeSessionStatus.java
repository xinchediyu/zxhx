package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 练习状态（practice_session，03 §7）。提前结束=abandoned，已作答保留计入统计。
 * 编号只追加不重排。
 */
@Getter
public enum PracticeSessionStatus implements BaseEnum {

    IN_PROGRESS(1, "进行中"),
    COMPLETED(2, "已完成"),
    ABANDONED(3, "提前结束");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    PracticeSessionStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static PracticeSessionStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (PracticeSessionStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的练习状态编码: " + value);
    }
}
