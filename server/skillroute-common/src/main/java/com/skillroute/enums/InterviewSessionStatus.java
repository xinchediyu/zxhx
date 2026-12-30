package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 会话状态（interview_session，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum InterviewSessionStatus implements BaseEnum {

    IN_PROGRESS(1, "进行中"),
    COMPLETED(2, "已完成"),
    TERMINATED(3, "已终止");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    InterviewSessionStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static InterviewSessionStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (InterviewSessionStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的会话状态编码: " + value);
    }
}
