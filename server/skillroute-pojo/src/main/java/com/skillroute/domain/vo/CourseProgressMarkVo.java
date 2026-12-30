package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 课程进度标记结果（C-A3-07/08 响应，course_progress 主体）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程进度标记结果")
public class CourseProgressMarkVo {

    /** 进度记录 ID */
    @Schema(description = "进度记录 ID")
    private Long id;
    /** 学员 ID */
    @Schema(description = "学员 ID")
    private Long studentId;
    /** 课程 ID */
    @Schema(description = "课程 ID")
    private Long courseId;
    /** 学习状态：started=已开始 completed=已学完 */
    @Schema(description = "学习状态：started=已开始 completed=已学完")
    private String status;
    /** 开始时间（UTC） */
    @Schema(description = "开始时间（UTC）")
    private LocalDateTime startTime;
    /** 学完时间（UTC，未学完为 NULL） */
    @Schema(description = "学完时间（UTC，未学完为 NULL）")
    private LocalDateTime completeTime;
}
