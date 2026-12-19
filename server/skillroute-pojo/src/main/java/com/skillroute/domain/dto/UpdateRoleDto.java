package com.skillroute.domain.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-13 角色修改：role_code 不可改（04 §4.11）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoleDto {

    /** 角色名称（选填，空则不更新） */
    @Schema(description = "角色名称（选填，空则不更新）")
    @Size(max = 50, message = "角色名称长度不能超过 50 位")
    private String roleName;

    /** 数据范围（选填）：all/own */
    @Schema(description = "数据范围（选填）：all/own")
    @Pattern(regexp = "all|own", message = "数据范围取值须为 all 或 own")
    private String dataScope;

    /** 角色职责描述（选填，传 null 清空） */
    @Schema(description = "角色职责描述（选填，传 null 清空）")
    @Size(max = 200, message = "描述长度不能超过 200 位")
    private String description;

    /** 角色状态（选填）：active/disabled */
    @Schema(description = "角色状态（选填）：active/disabled")
    @Pattern(regexp = "active|disabled", message = "状态取值须为 active 或 disabled")
    private String status;
}
