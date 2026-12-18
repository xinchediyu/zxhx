package com.skillroute.domain.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.util.List;

/**
 * 统一响应结构（04 §2.1 Q1 拍板终稿，D10 落文）。
 * 成功：{code:0, message:"success", data}；失败：真实 HTTP 状态码 + code 业务码，data 恒为 null。
 * fieldErrors 仅 code=20001 参数校验失败时出现（api-rules 5.4）。
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class R<T> {

    /** 业务错误码（0=成功；五位分段见 04 附录 A，一经发布不复用不改义） */
    @Schema(description = "业务错误码（0=成功；五位分段见 04 附录 A，一经发布不复用不改义）")
    private final int code;
    /** 提示信息（面向用户的中文；成功固定 success） */
    @Schema(description = "提示信息（面向用户的中文；成功固定 success）")
    private final String message;
    /** 失败恒为 null 也须输出（契约：data 字段始终存在），故显式 ALWAYS */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    /** 业务数据（失败恒为 null 且字段始终存在；成功为业务对象或空对象） */
    @Schema(description = "业务数据（失败恒为 null 且字段始终存在；成功为业务对象或空对象）")
    private final T data;
    /** 契约特例：04 §2.1 示例为驼峰 fieldErrors（全局 SNAKE_CASE 下须显式钉住） */
    @JsonProperty("fieldErrors")
    /** 逐字段校验错误（仅 code=20001 时返回，驼峰为 04 §2.1 契约特例） */
    @Schema(description = "逐字段校验错误（仅 code=20001 时返回，驼峰为 04 §2.1 契约特例）")
    private final List<FieldErrorItem> fieldErrors;

    private R(int code, String message, T data, List<FieldErrorItem> fieldErrors) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.fieldErrors = fieldErrors;
    }

    /**
     * 成功响应（code=0，HTTP 2xx）。
     *
     * @param data 业务数据（无数据体的操作传空对象 Map.of()）
     * @return 统一成功信封
     */
    public static <T> R<T> ok(T data) {
        return new R<>(0, "success", data, null);
    }

    /**
     * 失败响应（data 恒为 null，HTTP 状态码由调用方按 04 §2.2 决定）。
     *
     * @param code    业务错误码（04 附录 A，五位分段）
     * @param message 面向用户的中文提示（不泄露内部实现）
     * @return 统一失败信封
     */
    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null, null);
    }

    /**
     * 失败响应（参数校验类，携带逐字段错误）。
     *
     * @param code        业务错误码（通常 20001）
     * @param message     面向用户的中文提示
     * @param fieldErrors 逐字段错误明细（api-rules 5.4）
     * @return 统一失败信封（含 fieldErrors）
     */
    public static <T> R<T> fail(int code, String message, List<FieldErrorItem> fieldErrors) {
        return new R<>(code, message, null, fieldErrors);
    }

    /** 参数校验逐字段错误（api-rules 5.4） */
    public record FieldErrorItem(
            /** 出错字段名（04 §2.1 契约驼峰，如 old_password） */
            @Schema(description = "出错字段名（04 §2.1 契约驼峰，如 old_password）")
            String field,

            /** 字段错误原因（面向用户的中文说明） */
            @Schema(description = "字段错误原因（面向用户的中文说明）")
            String message) {
    }
}
