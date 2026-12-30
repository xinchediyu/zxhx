package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.InterviewSessionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 面试会话（表 interview_session，03 面试题域）。
 */
@TableName("interview_session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试会话")
public class InterviewSession {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 引用模板 ID（逻辑关联 interview_template.id，改模板不影响本会话） */
    @Schema(description = "引用模板 ID（逻辑关联 interview_template.id，改模板不影响本会话）")
    private Long templateId;
    /** 方向快照：路线 ID（逻辑关联 route.id） */
    @Schema(description = "方向快照：路线 ID（逻辑关联 route.id）")
    private Long routeId;
    /** 阶段快照：阶段 ID（逻辑关联 stage.id） */
    @Schema(description = "阶段快照：阶段 ID（逻辑关联 stage.id）")
    private Long stageId;
    /** 方向名称快照（报告同方向对比口径依据） */
    @Schema(description = "方向名称快照（报告同方向对比口径依据）")
    private String routeName;
    /** 阶段名称快照 */
    @Schema(description = "阶段名称快照")
    private String stageName;
    /** 难度快照：easy/medium/hard */
    @Schema(description = "难度快照：easy/medium/hard")
    private String difficulty;
    /** 实际题目数（组卷成功后的题量） */
    @Schema(description = "实际题目数（组卷成功后的题量）")
    private Integer questionCount;
    /** 追问模式快照：false=普通 true=追问 */
    @Schema(description = "追问模式快照：false=普通 true=追问")
    private Boolean followupEnabled;
    /** 追问轮数快照：1~2 */
    @Schema(description = "追问轮数快照：1~2")
    private Integer followupRounds;
    /** 题目范围快照：all=全库 spec=指定知识点 */
    @Schema(description = "题目范围快照：all=全库 spec=指定知识点")
    private String scopeMode;
    /** 粘贴的 JD 文本（画像+JD 生成面试依据，可空） */
    @Schema(description = "粘贴的 JD 文本（画像+JD 生成面试依据，可空）")
    private String jdText;
    /** 会话状态：1=进行中 2=已完成 3=已终止（InterviewSessionStatus） */
    @Schema(description = "会话状态：1=进行中 2=已完成 3=已终止")
    private InterviewSessionStatus status;
    /** 当前题号（断线恢复/超时推进定位） */
    @Schema(description = "当前题号（断线恢复/超时推进定位）")
    private Integer currentSeq;
    /** 当前题作答截止时间（UTC，单题 5 分钟，D20 懒检查+兜底扫描） */
    @Schema(description = "当前题作答截止时间（UTC，单题 5 分钟，D20 懒检查+兜底扫描）")
    private LocalDateTime questionDeadlineAt;
    /** 已作答题数 */
    @Schema(description = "已作答题数")
    private Integer answeredCount;
    /** 面试用时（秒） */
    @Schema(description = "面试用时（秒）")
    private Integer totalDurationSec;
    /** 综合评分（百分制=各题得分均值 x 10，未作答计 0 分入均值） */
    @Schema(description = "综合评分（百分制=各题得分均值 x 10，未作答计 0 分入均值）")
    private BigDecimal overallScore;
    /** 等级：excellent=优秀（不低于 85）good=良好（70~84）pass=合格（60~69）needs_improvement=待提升（低于 60） */
    @Schema(description = "等级：excellent=优秀（不低于 85）good=良好（70~84）pass=合格（60~69）needs_improvement=待提升（低于 60）")
    private String grade;
    /** 结束原因：all_done=全部答完 early_end=提前结束 timeout=末题超时 error=异常终止 */
    @Schema(description = "结束原因：all_done=全部答完 early_end=提前结束 timeout=末题超时 error=异常终止")
    private String endReason;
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
