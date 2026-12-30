package com.skillroute.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 视频状态（bilibili_video.video_status，03 §7）。
 * 编号只追加不重排。
 */
@Getter
public enum VideoStatus implements BaseEnum {

    NORMAL(1, "正常"),
    INVALID(2, "已失效");

    @JsonValue
    @EnumValue
    int value;
    String desc;

    VideoStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static VideoStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (VideoStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的视频状态编码: " + value);
    }
}
