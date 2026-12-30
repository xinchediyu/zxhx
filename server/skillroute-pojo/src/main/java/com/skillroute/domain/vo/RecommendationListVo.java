package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 轻推荐区块（C-A2-01 recommendations，C-A8-01 同构；批 2 规则兜底 Top5）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "轻推荐区块")
public class RecommendationListVo {

    /** 推荐条目（≤5 条） */
    @Schema(description = "推荐条目（≤5 条）")
    private List<RecommendationItemVo> items;
    /** 整体来源：rule=规则 ai=智能推荐 */
    @Schema(description = "整体来源：rule=规则 ai=智能推荐")
    private String source;
}
