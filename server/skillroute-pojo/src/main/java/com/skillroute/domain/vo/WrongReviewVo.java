package com.skillroute.domain.vo;

import com.skillroute.enums.MasteryStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 待复习错题区块（C-A2-01 wrong_review，登录态）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "待复习错题区块")
public class WrongReviewVo {

    /** 今日到期复习题数（weak 且入本满 3 天口径） */
    @Schema(description = "今日到期复习题数（weak 且入本满 3 天）")
    private Long todayCount;
    /** 到期错题摘要 Top3（按最近答错时间升序） */
    @Schema(description = "到期错题摘要 Top3")
    private List<WrongReviewItemVo> topItems;

    /**
     * 错题摘要条目
     *
     * @param questionId 题目 ID
     * @param content 题干摘要
     * @param masteryStatus 掌握状态 1=薄弱/2=已掌握
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "错题摘要条目")
    public static class WrongReviewItemVo {
        @Schema(description = "题目 ID")
        private Long questionId;
        @Schema(description = "题干摘要")
        private String content;
        @Schema(description = "掌握状态 1=薄弱/2=已掌握")
        private MasteryStatus masteryStatus;
    }
}
