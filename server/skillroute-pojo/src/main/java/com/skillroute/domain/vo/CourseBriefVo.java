package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 课程摘要（路线详情 stages[].courses[] 元素，B-B1-19）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程摘要")
public class CourseBriefVo {

    /** 课程 ID */
    @Schema(description = "课程 ID")
    private Long id;
    /** 课程名称 */
    @Schema(description = "课程名称")
    private String courseName;
    /** 状态：draft/published/offline */
    @Schema(description = "状态：draft/published/offline")
    private String status;
    /** 关联视频摘要 */
    @Schema(description = "关联视频摘要")
    private VideoBriefVo video;
}
