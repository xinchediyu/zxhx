package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 阶段视图（B-B1-05~08 响应，stage 全字段 + subject_name）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "阶段视图")
public class StageVo {

    /** 主键 ID */
    @Schema(description = "主键 ID")
    private Long id;
    /** 所属学科 ID */
    @Schema(description = "所属学科 ID")
    private Long subjectId;
    /** 阶段名称 */
    @Schema(description = "阶段名称")
    private String stageName;
    /** 阶段描述 */
    @Schema(description = "阶段描述")
    private String description;
    /** 状态：1=草稿/2=已发布/3=已下线 */
    @Schema(description = "状态：1=草稿/2=已发布/3=已下线")
    private ContentStatus status;
    /** 所属学科名称（join 结果） */
    @Schema(description = "所属学科名称（join 结果）")
    private String subjectName;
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
