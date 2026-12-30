package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 判分状态（practice_answer.grading_status、interview_question.scoring_status 共用，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum GradingStatus implements BaseEnum {

    PENDING(1, "评分中"),
    GRADED(2, "已判分"),
    FAILED(3, "判分失败");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    GradingStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static GradingStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (GradingStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的判分状态编码: " + value);
    }
}
