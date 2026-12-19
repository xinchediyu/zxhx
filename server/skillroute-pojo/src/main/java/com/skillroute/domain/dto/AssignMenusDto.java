package com.skillroute.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-15 菜单分配请求（menu_ids 全量覆盖 sys_role_menu）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignMenusDto {

    /** 菜单 ID 列表（全量覆盖；须为存在且未删除的菜单，可为空数组表示清空） */
    @Schema(description = "菜单 ID 列表（全量覆盖；须为存在且未删除的菜单，可为空数组表示清空）")
    @NotNull(message = "菜单 ID 列表不能为空")
    private List<Long> menuIds;
}
