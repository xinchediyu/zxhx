package com.skillroute.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 统一响应结构（04 §2.1 Q1 拍板终稿，D10 落文）。
 * 成功：{code:0, message:"success", data}；失败：真实 HTTP 状态码 + code 业务码，data 恒为 null。
 * fieldErrors 仅 code=20001 参数校验失败时出现（api-rules 5.4）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class R<T> {

    private final int code;
    private final String message;
    /** 失败恒为 null 也须输出（契约：data 字段始终存在），故显式 ALWAYS */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private final T data;
    /** 契约特例：04 §2.1 示例为驼峰 fieldErrors（全局 SNAKE_CASE 下须显式钉住） */
    @JsonProperty("fieldErrors")
    private final List<FieldErrorItem> fieldErrors;

    private R(int code, String message, T data, List<FieldErrorItem> fieldErrors) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.fieldErrors = fieldErrors;
    }

    public static <T> R<T> ok(T data) {
        return new R<>(0, "success", data, null);
    }

    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null, null);
    }

    public static <T> R<T> fail(int code, String message, List<FieldErrorItem> fieldErrors) {
        return new R<>(code, message, null, fieldErrors);
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public List<FieldErrorItem> getFieldErrors() {
        return fieldErrors;
    }

    /** 参数校验逐字段错误（api-rules 5.4） */
    public record FieldErrorItem(String field, String message) {
    }
}
