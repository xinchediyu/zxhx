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
 * 课程-知识点关联（表 course_knowledge_rel，03 内容域）。
 */
@TableName("course_knowledge_rel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程-知识点关联")
public class CourseKnowledgeRel {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 课程 ID（逻辑关联 course.id） */
    @Schema(description = "课程 ID（逻辑关联 course.id）")
    private Long courseId;
    /** 知识点 ID（须为子级且与课程同学科） */
    @Schema(description = "知识点 ID（须为子级且与课程同学科）")
    private Long knowledgePointId;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
