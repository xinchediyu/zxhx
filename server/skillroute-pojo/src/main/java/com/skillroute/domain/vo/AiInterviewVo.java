package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 近期面试区块（C-A2-01 ai_interview，登录态；配额口径与 C-A6-03 一致 limit=5）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "近期面试区块")
public class AiInterviewVo {

    /** 今日剩余面试配额（5 - 东八区业务日已创建数） */
    @Schema(description = "今日剩余面试配额（5 - 业务日已创建数）")
    private Long quotaRemaining;
    /** 最近一场面试 ID（无则 null） */
    @Schema(description = "最近一场面试 ID（无则 null）")
    private Long lastSessionId;
    /** 最近一场总分（无则 null） */
    @Schema(description = "最近一场总分（无则 null）")
    private Integer lastOverallScore;
}
