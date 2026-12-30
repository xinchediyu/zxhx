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
 * 面试模板题目范围（表 interview_template_scope，知识点圈选；批 2 仅用于删除引用校验）。
 */
@TableName("interview_template_scope")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试模板题目范围")
public class InterviewTemplateScope {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 模板 ID（逻辑关联 interview_template.id） */
    @Schema(description = "模板 ID（逻辑关联 interview_template.id）")
    private Long templateId;
    /** 知识点 ID（逻辑关联 knowledge_point.id） */
    @Schema(description = "知识点 ID（逻辑关联 knowledge_point.id）")
    private Long knowledgePointId;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
