package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 知识点（表 knowledge_point，03 内容域，挂学科固定两级，DQ-6）。
 */
@TableName("knowledge_point")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识点")
public class KnowledgePoint {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 所属学科 ID（逻辑关联 subject.id，知识点挂学科） */
    @Schema(description = "所属学科 ID（逻辑关联 subject.id，知识点挂学科）")
    private Long subjectId;
    /** 父级 ID（0=父级知识域本身） */
    @Schema(description = "父级 ID（0=父级知识域本身）")
    private Long parentId;
    /** 层级：1=知识域（父级） 2=最小标签（子级，课程/题目挂此级） */
    @Schema(description = "层级：1=知识域（父级） 2=最小标签（子级，课程/题目挂此级）")
    private Integer kpLevel;
    /** 知识点名称（uk_kp_subject_parent_name 同学科同级内唯一） */
    @Schema(description = "知识点名称（同学科同级内唯一）")
    private String kpName;
    /** 知识点描述（选填） */
    @Schema(description = "知识点描述（选填）")
    private String description;
    /** 状态：1=草稿 2=已发布 3=已下线（ContentStatus） */
    @Schema(description = "状态：1=草稿 2=已发布 3=已下线")
    private ContentStatus status;
    /** 创建人（逻辑关联 sys_user.id） */
    @Schema(description = "创建人（逻辑关联 sys_user.id）")
    private Long createUser;
    /** 逻辑删除：0=未删除；非 0=已删除（置本行 id，A 类） */
    @Schema(description = "逻辑删除：0=未删除；非 0=已删除（置本行 id）")
    private Long deleted;
    /** 最近修改人（逻辑关联 sys_user.id） */
    @Schema(description = "最近修改人（逻辑关联 sys_user.id）")
    private Long updateUser;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
