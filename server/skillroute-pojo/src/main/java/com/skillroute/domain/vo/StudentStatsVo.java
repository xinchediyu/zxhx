package com.skillroute.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 统计卡计算字段（04：不落表，应用层聚合）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentStatsVo {

    /** 练习题数（已交卷会话数） */
    @Schema(description = "练习题数（已交卷会话数）")
    private long practiceCount;

    /** 面试数（completed 会话数） */
    @Schema(description = "面试数（completed 会话数）")
    private long interviewCount;

    /** 错题数（weak 条数） */
    @Schema(description = "错题数（weak 条数）")
    private long wrongCount;
}
