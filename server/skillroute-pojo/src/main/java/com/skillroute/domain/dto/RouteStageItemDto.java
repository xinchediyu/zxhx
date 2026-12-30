package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 路线编排阶段项（B-B1-20/21 stages 数组元素）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线编排阶段项")
public class RouteStageItemDto {

    /** 阶段 ID（须存在未删） */
    @NotNull(message = "阶段 ID 不能为空")
    @Schema(description = "阶段 ID（须存在未删）")
    private Long stageId;
    /** 排序号（路线内不重复） */
    @NotNull(message = "排序号不能为空")
    @Schema(description = "排序号（路线内不重复）")
    private Integer sortOrder;
}
