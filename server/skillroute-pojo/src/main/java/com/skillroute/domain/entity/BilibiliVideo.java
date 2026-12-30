package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * B 站视频（表 bilibili_video，03 内容域 B 站课程库）。
 */
@TableName("bilibili_video")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频")
public class BilibiliVideo {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** BV 号（唯一键 uk_bv_code，创建后不可改） */
    @Schema(description = "BV 号（唯一键，创建后不可改）")
    private String bvCode;
    /** 视频名称（元数据拉取或手填） */
    @Schema(description = "视频名称（元数据拉取或手填）")
    private String title;
    /** 封面 URL（B 站元数据） */
    @Schema(description = "封面 URL（B 站元数据）")
    private String coverUrl;
    /** 时长（秒，B 站元数据） */
    @Schema(description = "时长（秒，B 站元数据）")
    private Integer durationSec;
    /** UP 主名称（B 站元数据） */
    @Schema(description = "UP 主名称（B 站元数据）")
    private String upName;
    /** 视频状态：1=正常 2=已失效（失效前台隐藏、后台标红，VideoStatus） */
    @Schema(description = "视频状态：1=正常 2=已失效（失效前台隐藏、后台标红）")
    private VideoStatus videoStatus;
    /** 最近失效检测时间（UTC，每日 1 次定时任务） */
    @Schema(description = "最近失效检测时间（UTC，每日 1 次定时任务）")
    private LocalDateTime lastCheckAt;
    /** 录入人（逻辑关联 sys_user.id） */
    @Schema(description = "录入人（逻辑关联 sys_user.id）")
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
