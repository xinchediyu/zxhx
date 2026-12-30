package com.skillroute.enums;

/**
 * 状态/结果枚举基接口（03 §7 数字口径）。
 * <p>
 * 约定：value 为对库与对前端的唯一数字编码，每组独立、从 1 连续、只追加不重排；
 * 枚举类以 @JsonValue 输出数字、@EnumValue 供 MyBatis-Plus 落库、
 * @JsonCreator DELEGATING 模式把入参数字解析为枚举。
 */
public interface BaseEnum {

    /** 数字编码（对库/对前端唯一口径） */
    int getValue();

    /** 中文含义（后台提示与日志用） */
    String getDesc();

    /** 按数字编码比对（null 不匹配） */
    default boolean equalsValue(Integer value) {
        return value != null && value == getValue();
    }
}
