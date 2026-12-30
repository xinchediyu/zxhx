package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程视图-详情（B-B1-10 响应，发布前预览 BR-CONT-06）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "课程视图-详情")
public class CourseDetailVo {

    /** 主键 ID */
    @Schema(description = "主键 ID")
    private Long id;
    /** 所属阶段 ID */
    @Schema(description = "所属阶段 ID")
    private Long stageId;
    /** 课程名称 */
    @Schema(description = "课程名称")
    private String courseName;
    /** 课程描述 */
    @Schema(description = "课程描述")
    private String description;
    /** 关联 B 站视频 ID */
    @Schema(description = "关联 B 站视频 ID")
    private Long videoId;
    /** 状态：1=草稿/2=已发布/3=已下线 */
    @Schema(description = "状态：1=草稿/2=已发布/3=已下线")
    private ContentStatus status;
    /** 所属阶段名称（join 结果） */
    @Schema(description = "所属阶段名称（join 结果）")
    private String stageName;
    /** 关联视频全字段 */
    @Schema(description = "关联视频全字段")
    private VideoBriefVo video;
    /** 关联知识点列表（子级） */
    @Schema(description = "关联知识点列表（子级）")
    private List<KnowledgePointVo> knowledgePoints;
    /** 创建人 */
    @Schema(description = "创建人")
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
