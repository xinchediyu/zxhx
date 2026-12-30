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
 * 学科（表 subject，03 内容域，内容池顶层）。
 */
@TableName("subject")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学科")
public class Subject {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学科名称（全局唯一 uk_sub_name） */
    @Schema(description = "学科名称（全局唯一）")
    private String subjectName;
    /** 学科描述（选填） */
    @Schema(description = "学科描述（选填）")
    private String description;
    /** 状态：1=草稿 2=已发布 3=已下线（ContentStatus） */
    @Schema(description = "状态：1=草稿 2=已发布 3=已下线")
    private ContentStatus status;
    /** 创建人（逻辑关联 sys_user.id） */
    @Schema(description = "创建人（逻辑关联 sys_user.id）")
    private Long createUser;
    /** 逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键，A 类） */
    @Schema(description = "逻辑删除：0=未删除；非 0=已删除（置本行 id，释放业务唯一键）")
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
