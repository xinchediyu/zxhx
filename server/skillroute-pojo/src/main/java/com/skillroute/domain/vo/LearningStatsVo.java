package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学习进度统计区块（C-A2-01 learning_stats，登录态，计算字段）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学习进度统计区块")
public class LearningStatsVo {

    /** 已学完课程数（本人 completed） */
    @Schema(description = "已学完课程数（本人 completed）")
    private Long learnedCourses;
    /** 可见课程总数（C 端 published 链口径） */
    @Schema(description = "可见课程总数（C 端 published 链口径）")
    private Long totalCourses;
    /** 练习会话数（本人） */
    @Schema(description = "练习会话数（本人）")
    private Long practiceCount;
    /** 错题本数（本人在本中） */
    @Schema(description = "错题本数（本人在本中）")
    private Long wrongCount;
    /** 面试场次数（本人） */
    @Schema(description = "面试场次数（本人）")
    private Long interviewCount;
}
