package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * C 端阶段条目（C-A3-02 路线详情 stages[] 元素，按 sort_order 升序）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端阶段条目")
public class StudentStageVo {

    /** 阶段 ID */
    @Schema(description = "阶段 ID")
    private Long id;
    /** 阶段名称 */
    @Schema(description = "阶段名称")
    private String stageName;
    /** 阶段描述 */
    @Schema(description = "阶段描述")
    private String description;
    /** 排序号 */
    @Schema(description = "排序号")
    private Integer sortOrder;
    /** 所属学科 ID */
    @Schema(description = "所属学科 ID")
    private Long subjectId;
    /** 所属学科名称（阶段头展示，2026-12-30） */
    @Schema(description = "所属学科名称")
    private String subjectName;
    /** 阶段下可见课程（published 且视频正常，失效隐藏 FR-ROUTE-06） */
    @Schema(description = "阶段下可见课程（published 且视频正常）")
    private List<StudentCourseVo> courses;
}
