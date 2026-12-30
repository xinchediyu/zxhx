package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 轻推荐条目（C-A8-01 元素结构，C-A2-01 内嵌同构；批 2=规则兜底 source=rule）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "轻推荐条目")
public class RecommendationItemVo {

    /** 目标类型：route/course/quiz */
    @Schema(description = "目标类型：route/course/quiz")
    private String targetType;
    /** 目标 ID */
    @Schema(description = "目标 ID")
    private Long targetId;
    /** 目标名称 */
    @Schema(description = "目标名称")
    private String targetName;
    /** 前端跳转定位串（如 /routes/{id}） */
    @Schema(description = "前端跳转定位串（如 /routes/{id}）")
    private String targetRef;
    /** 推荐理由（展示文案） */
    @Schema(description = "推荐理由（展示文案）")
    private String reason;
    /** 来源：rule=规则 ai=智能推荐 */
    @Schema(description = "来源：rule=规则 ai=智能推荐")
    private String source;
}
