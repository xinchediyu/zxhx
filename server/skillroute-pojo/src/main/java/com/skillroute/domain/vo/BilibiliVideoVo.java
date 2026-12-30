package com.skillroute.domain.vo;

import com.skillroute.enums.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * B 站视频视图（B-B2-01~04/08 响应，bilibili_video 全字段 + ref_course_count 计算字段）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频视图")
public class BilibiliVideoVo {

    /** 主键 ID */
    @Schema(description = "主键 ID")
    private Long id;
    /** BV 号（唯一） */
    @Schema(description = "BV 号（唯一）")
    private String bvCode;
    /** 视频名称 */
    @Schema(description = "视频名称")
    private String title;
    /** 封面 URL（B 站元数据） */
    @Schema(description = "封面 URL（B 站元数据）")
    private String coverUrl;
    /** 时长（秒） */
    @Schema(description = "时长（秒）")
    private Integer durationSec;
    /** UP 主名称 */
    @Schema(description = "UP 主名称")
    private String upName;
    /** 视频状态：1=正常 2=已失效（列表标红） */
    @Schema(description = "视频状态：1=正常 2=已失效（列表标红）")
    private VideoStatus videoStatus;
    /** 最近失效检测时间（UTC） */
    @Schema(description = "最近失效检测时间（UTC）")
    private LocalDateTime lastCheckAt;
    /** 引用课程数（计算字段，删除确认用） */
    @Schema(description = "引用课程数（计算字段，删除确认用）")
    private Long refCourseCount;
    /** 录入人 */
    @Schema(description = "录入人")
    private Long createUser;
    /** 最近修改人 */
    @Schema(description = "最近修改人")
    private Long updateUser;
    /** 逻辑删除标记（0=未删除） */
    @Schema(description = "逻辑删除标记（0=未删除）")
    private Long deleted;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
