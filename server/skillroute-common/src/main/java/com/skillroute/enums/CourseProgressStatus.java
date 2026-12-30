package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 课程学习状态（course_progress，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum CourseProgressStatus implements BaseEnum {

    STARTED(1, "已开始"),
    COMPLETED(2, "已学完");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    CourseProgressStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CourseProgressStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (CourseProgressStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的课程学习状态编码: " + value);
    }
}
