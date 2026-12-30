package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 评测任务状态（eval_task.status，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum EvalTaskStatus implements BaseEnum {

    RUNNING(1, "执行中"),
    COMPLETED(2, "已完成"),
    FAILED(3, "失败");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    EvalTaskStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static EvalTaskStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (EvalTaskStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的评测任务状态编码: " + value);
    }
}
