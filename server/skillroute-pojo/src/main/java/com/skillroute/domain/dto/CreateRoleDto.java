package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-12 角色新增：role_code 全局唯一（含已删占用）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRoleDto {

    /** 角色编码（如 custom_editor，全局唯一） */
    @Schema(description = "角色编码（如 custom_editor，全局唯一）")
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码长度不能超过 50 位")
    private String roleCode;

    /** 角色名称（如 内容编辑） */
    @Schema(description = "角色名称（如 内容编辑）")
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过 50 位")
    private String roleName;

    /** 数据范围（必填）：all=全部 own=仅本人相关 */
    @Schema(description = "数据范围（必填）：all=全部 own=仅本人相关")
    @NotNull(message = "数据范围不能为空")
    @Pattern(regexp = "all|own", message = "数据范围取值须为 all 或 own")
    private String dataScope;

    /** 角色职责描述（选填） */
    @Schema(description = "角色职责描述（选填）")
    @Size(max = 200, message = "描述长度不能超过 200 位")
    private String description;
}
