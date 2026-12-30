package com.skillroute.domain.vo;

import com.skillroute.enums.CourseProgressStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * C 端课程进度（C-A3-02/03 progress 字段；未登录为 LoginRequiredVo）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端课程进度")
public class StudentProgressVo {

    /** 学习状态：1=已开始 2=已学完 */
    @Schema(description = "学习状态：1=已开始 2=已学完")
    private CourseProgressStatus status;
    /** 开始时间（UTC） */
    @Schema(description = "开始时间（UTC）")
    private LocalDateTime startTime;
    /** 学完时间（UTC，未学完为 NULL） */
    @Schema(description = "学完时间（UTC，未学完为 NULL）")
    private LocalDateTime completeTime;
}
