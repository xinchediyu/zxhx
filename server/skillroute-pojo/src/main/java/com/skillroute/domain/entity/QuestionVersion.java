package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.QuestionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 题目版本（表 question_version，03 题库域状态机宿主；批 2 仅用于内容删除引用校验）。
 */
@TableName("question_version")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "题目版本")
public class QuestionVersion {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 所属逻辑题目 ID（逻辑关联 question.id） */
    @Schema(description = "所属逻辑题目 ID（逻辑关联 question.id）")
    private Long questionId;
    /** 版本号（从 1 递增） */
    @Schema(description = "版本号（从 1 递增）")
    private Integer versionNo;
    /** 题型：judge=判断 single=单选 multi=多选 short=简答 */
    @Schema(description = "题型：judge/single/multi/short")
    private String questionType;
    /** 学科 ID（直接关联字段，学科随阶段联动） */
    @Schema(description = "学科 ID（直接关联字段）")
    private Long subjectId;
    /** 阶段 ID（直接关联字段） */
    @Schema(description = "阶段 ID（直接关联字段）")
    private Long stageId;
    /** 难度：easy=简单 medium=中等 hard=困难 */
    @Schema(description = "难度：easy/medium/hard")
    private String difficulty;
    /** 题干（纯文本） */
    @Schema(description = "题干（纯文本）")
    private String content;
    /** 答案 */
    @Schema(description = "答案")
    private String answer;
    /** 解析（可空） */
    @Schema(description = "解析（可空）")
    private String analysis;
    /** 状态：1=草稿 2=待审核 3=已驳回 4=已上架 5=已下架（QuestionStatus） */
    @Schema(description = "状态：1=草稿 2=待审核 3=已驳回 4=已上架 5=已下架")
    private QuestionStatus status;
    /** 审核备注/驳回理由 */
    @Schema(description = "审核备注/驳回理由")
    private String reviewNote;
    /** 审核人 */
    @Schema(description = "审核人")
    private Long reviewedBy;
    /** 审核时间（UTC） */
    @Schema(description = "审核时间（UTC）")
    private LocalDateTime reviewedAt;
    /** 来源：manual=手工录入 import=Excel 导入 ai=AI 辅助草稿 */
    @Schema(description = "来源：manual/import/ai")
    private String source;
    /** 创建人 */
    @Schema(description = "创建人")
    private Long createUser;
    /** 最近修改人 */
    @Schema(description = "最近修改人")
    private Long updateUser;
    /** 逻辑删除：0=未删除 1=已删除（B 类，随题目级联） */
    @Schema(description = "逻辑删除：0=未删除 1=已删除")
    private Integer deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
