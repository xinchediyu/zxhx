package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 题目状态（question_version，审核一步制：通过即上架，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum QuestionStatus implements BaseEnum {

    DRAFT(1, "草稿"),
    PENDING(2, "待审核"),
    REJECTED(3, "已驳回"),
    ONSHELF(4, "已上架"),
    OFFSHELF(5, "已下架");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    QuestionStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static QuestionStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (QuestionStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的题目状态编码: " + value);
    }
}
