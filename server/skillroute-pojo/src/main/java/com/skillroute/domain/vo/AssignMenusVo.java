package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * B-B12-15 菜单分配响应。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignMenusVo {

    /** 被分配的角色 ID */
    @Schema(description = "被分配的角色 ID")
    private Long roleId;

    /** 分配后的菜单数量 */
    @Schema(description = "分配后的菜单数量")
    private long menuCount;
}
