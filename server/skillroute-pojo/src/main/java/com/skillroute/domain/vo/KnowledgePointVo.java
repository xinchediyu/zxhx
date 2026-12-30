package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 知识点视图（B-B1-14~17 响应，knowledge_point 全字段）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识点视图")
public class KnowledgePointVo {

    /** 主键 ID */
    @Schema(description = "主键 ID")
    private Long id;
    /** 所属学科 ID */
    @Schema(description = "所属学科 ID")
    private Long subjectId;
    /** 父级 ID（0=一级知识域） */
    @Schema(description = "父级 ID（0=一级知识域）")
    private Long parentId;
    /** 层级：1=知识域 2=最小标签 */
    @Schema(description = "层级：1=知识域 2=最小标签")
    private Integer kpLevel;
    /** 知识点名称 */
    @Schema(description = "知识点名称")
    private String kpName;
    /** 知识点描述 */
    @Schema(description = "知识点描述")
    private String description;
    /** 状态：1=草稿/2=已发布/3=已下线 */
    @Schema(description = "状态：1=草稿/2=已发布/3=已下线")
    private ContentStatus status;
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
