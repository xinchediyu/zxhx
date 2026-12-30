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
 * 题目-知识点标签关联（表 question_knowledge_rel，版本级；批 2 仅用于删除引用校验）。
 */
@TableName("question_knowledge_rel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "题目-知识点标签关联")
public class QuestionKnowledgeRel {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 题目版本 ID（逻辑关联 question_version.id） */
    @Schema(description = "题目版本 ID（逻辑关联 question_version.id）")
    private Long questionVersionId;
    /** 知识点 ID（逻辑关联 knowledge_point.id） */
    @Schema(description = "知识点 ID（逻辑关联 knowledge_point.id）")
    private Long knowledgePointId;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
