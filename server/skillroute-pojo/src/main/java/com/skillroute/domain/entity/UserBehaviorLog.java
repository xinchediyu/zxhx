package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 行为埋点流水（表 user_behavior_log，D11 统一记录）。
 */
@TableName("user_behavior_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "行为埋点流水")
public class UserBehaviorLog {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 行为类型：learning=学习 practice=练习 exam=考试 wrongbook=错题复习 interview=面试 report=查看报告 appeal=申诉 */
    @Schema(description = "行为类型：learning/practice/exam/wrongbook/interview/report/appeal")
    private String behaviorType;
    /** 关联对象类型：course/practice_session/interview_session 等 */
    @Schema(description = "关联对象类型：course/practice_session/interview_session 等")
    private String refType;
    /** 关联对象 ID */
    @Schema(description = "关联对象 ID")
    private Long refId;
    /** 知识点标签 ID 数组 JSON（明确约定的结构化存储） */
    @Schema(description = "知识点标签 ID 数组 JSON")
    private String knowledgePointIds;
    /** 行为时间（UTC，活跃学员按日统计依据） */
    @Schema(description = "行为时间（UTC）")
    private LocalDateTime createTime;
}
