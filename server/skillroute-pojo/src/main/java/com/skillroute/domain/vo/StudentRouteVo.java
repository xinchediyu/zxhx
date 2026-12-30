package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * C 端路线卡片（C-A3-01 列表项，含计算字段）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端路线卡片")
public class StudentRouteVo {

    /** 路线 ID */
    @Schema(description = "路线 ID")
    private Long id;
    /** 路线名称 */
    @Schema(description = "路线名称")
    private String routeName;
    /** 路线说明 */
    @Schema(description = "路线说明")
    private String description;
    /** 路线封面 URL */
    @Schema(description = "路线封面 URL")
    private String coverUrl;
    /** 状态（C 端仅 published 可见） */
    @Schema(description = "状态（C 端仅 published 可见）")
    private ContentStatus status;
    /** 阶段数（计算字段） */
    @Schema(description = "阶段数（计算字段）")
    private Long stageCount;
    /** 可见课程数（计算字段，失效隐藏课程不计入） */
    @Schema(description = "可见课程数（计算字段，失效隐藏课程不计入）")
    private Long courseCount;
}
