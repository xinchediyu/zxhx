package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.CourseProgressStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 课程学习进度（表 course_progress，FR-ROUTE-05，每学员每课程一行）。
 */
@TableName("course_progress")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程学习进度")
public class CourseProgress {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 课程 ID（逻辑关联 course.id） */
    @Schema(description = "课程 ID（逻辑关联 course.id）")
    private Long courseId;
    /** 学习状态：1=已开始 2=已学完（CourseProgressStatus） */
    @Schema(description = "学习状态：1=已开始 2=已学完")
    private CourseProgressStatus status;
    /** 开始时间（UTC，首次点击；重复点击幂等不覆盖） */
    @Schema(description = "开始时间（UTC，首次点击；重复点击幂等不覆盖）")
    private LocalDateTime startTime;
    /** 学完时间（UTC，未学完为 NULL） */
    @Schema(description = "学完时间（UTC，未学完为 NULL）")
    private LocalDateTime completeTime;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
