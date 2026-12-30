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
 * 课程（表 course，03 内容域，归属阶段、关联 B 站视频）。
 */
@TableName("course")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程")
public class Course {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 所属阶段 ID（逻辑关联 stage.id） */
    @Schema(description = "所属阶段 ID（逻辑关联 stage.id）")
    private Long stageId;
    /** 课程名称（uk_crs_stage_name 同阶段内唯一） */
    @Schema(description = "课程名称（同阶段内唯一）")
    private String courseName;
    /** 课程描述（选填） */
    @Schema(description = "课程描述（选填）")
    private String description;
    /** 关联 B 站视频 ID（逻辑关联 bilibili_video.id，可空） */
    @Schema(description = "关联 B 站视频 ID（逻辑关联 bilibili_video.id，可空）")
    private Long videoId;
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
