package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 内容状态（subject/stage/course/knowledge_point/route/interview_template 共用，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum ContentStatus implements BaseEnum {

    DRAFT(1, "草稿"),
    PUBLISHED(2, "已发布"),
    OFFLINE(3, "已下线");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    ContentStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ContentStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (ContentStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的内容状态编码: " + value);
    }
}
