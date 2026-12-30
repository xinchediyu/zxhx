package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.PracticeSessionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 练习会话（表 practice_session：练习/模拟考试/错题重做，03 练习域）。
 */
@TableName("practice_session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "练习会话")
public class PracticeSession {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 模式：practice=练习 exam=模拟考试 redo=错题重做 */
    @Schema(description = "模式：practice=练习 exam=模拟考试 redo=错题重做")
    private String mode;
    /** 筛选条件快照 JSON（order/题型/学科/阶段/知识点/难度等，按模式取用） */
    @Schema(description = "筛选条件快照 JSON（order/题型/学科/阶段/知识点/难度等，按模式取用）")
    private String filterSnapshot;
    /** 实际组卷/抽题数（题库不足按实际题量） */
    @Schema(description = "实际组卷/抽题数（题库不足按实际题量）")
    private Integer questionCount;
    /** 答对题数（单题得分不低于 6 计对） */
    @Schema(description = "答对题数（单题得分不低于 6 计对）")
    private Integer correctCount;
    /** 总得分（各题得分合计，百分制=total_score/(question_count*10)*100） */
    @Schema(description = "总得分（各题得分合计，百分制=total_score/(question_count*10)*100）")
    private BigDecimal totalScore;
    /** 用时（秒，小结/统计用） */
    @Schema(description = "用时（秒，小结/统计用）")
    private Integer durationSec;
    /** 状态：1=进行中 2=已完成 3=提前结束（PracticeSessionStatus） */
    @Schema(description = "状态：1=进行中 2=已完成 3=提前结束")
    private PracticeSessionStatus status;
    /** 考试到时自动交卷标记：false=手动交卷 true=自动交卷（D20） */
    @Schema(description = "考试到时自动交卷标记：false=手动交卷 true=自动交卷（D20）")
    private Boolean autoSubmit;
    /** 考试截止时间（UTC，=题量 x 3 分钟；练习/重做为 NULL） */
    @Schema(description = "考试截止时间（UTC，=题量 x 3 分钟；练习/重做为 NULL）")
    private LocalDateTime deadlineAt;
    /** 开始时间（UTC） */
    @Schema(description = "开始时间（UTC）")
    private LocalDateTime startedAt;
    /** 结束时间（UTC） */
    @Schema(description = "结束时间（UTC）")
    private LocalDateTime finishedAt;
    /** 逻辑删除：0=未删除 1=已删除 */
    @Schema(description = "逻辑删除：0=未删除 1=已删除")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
