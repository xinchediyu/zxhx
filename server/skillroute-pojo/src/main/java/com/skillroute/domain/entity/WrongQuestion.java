package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.MasteryStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 错题本（表 wrong_question，03 练习域）。
 */
@TableName("wrong_question")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "错题本")
public class WrongQuestion {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 题目 ID（逻辑关联 question.id，展示/重做取当前生效版本） */
    @Schema(description = "题目 ID（逻辑关联 question.id，展示/重做取当前生效版本）")
    private Long questionId;
    /** 累计错误次数（徽章：1=偶尔错误 2=多次错误 不低于 3=高频易错） */
    @Schema(description = "累计错误次数（徽章：1=偶尔错误 2=多次错误 不低于 3=高频易错）")
    private Integer errorCount;
    /** 重做次数（重做模式作答累计） */
    @Schema(description = "重做次数（重做模式作答累计）")
    private Integer redoCount;
    /** 连续答对计数（0~3，展示 已纠正 N/3；答错清零重计） */
    @Schema(description = "连续答对计数（0~3，展示 已纠正 N/3；答错清零重计）")
    private Integer correctStreak;
    /** 掌握状态：1=薄弱 2=已掌握（连对 3 次自动流转，MasteryStatus） */
    @Schema(description = "掌握状态：1=薄弱 2=已掌握（连对 3 次自动流转）")
    private MasteryStatus masteryStatus;
    /** 首次入本原因码：wrong=答错 unanswered_exam=考试未作答 short_fail=简答 3 次未过 */
    @Schema(description = "首次入本原因码：wrong=答错 unanswered_exam=考试未作答 short_fail=简答 3 次未过")
    private String errorReasonCode;
    /** 首次入本时间（UTC） */
    @Schema(description = "首次入本时间（UTC）")
    private LocalDateTime firstWrongAt;
    /** 最近答错时间（UTC，排序/复习用） */
    @Schema(description = "最近答错时间（UTC，排序/复习用）")
    private LocalDateTime lastWrongAt;
    /** 逻辑删除：0=在本中 1=已移除（移除后再错恢复本行并累计错误次数） */
    @Schema(description = "逻辑删除：0=在本中 1=已移除（移除后再错恢复本行并累计错误次数）")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
