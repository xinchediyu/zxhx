package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 路线编排阶段项（B-B1-19/20/21 响应 stages 元素，按 sort_order 升序）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线编排阶段项")
public class RouteStageVo {

    /** 阶段 ID */
    @Schema(description = "阶段 ID")
    private Long stageId;
    /** 阶段名称 */
    @Schema(description = "阶段名称")
    private String stageName;
    /** 所属学科 ID */
    @Schema(description = "所属学科 ID")
    private Long subjectId;
    /** 排序号 */
    @Schema(description = "排序号")
    private Integer sortOrder;
    /** 阶段下课程摘要列表 */
    @Schema(description = "阶段下课程摘要列表")
    private List<CourseBriefVo> courses;
}
