package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 路线视图-详情（B-B1-19/20/21 响应，route 全字段 + stages 编排）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线视图-详情")
public class RouteDetailVo {

    /** 主键 ID */
    @Schema(description = "主键 ID")
    private Long id;
    /** 路线名称 */
    @Schema(description = "路线名称")
    private String routeName;
    /** 路线说明 */
    @Schema(description = "路线说明")
    private String description;
    /** 路线封面 URL */
    @Schema(description = "路线封面 URL")
    private String coverUrl;
    /** 状态：1=草稿/2=已发布/3=已下线 */
    @Schema(description = "状态：1=草稿/2=已发布/3=已下线")
    private ContentStatus status;
    /** 阶段编排（按 sort_order 升序） */
    @Schema(description = "阶段编排（按 sort_order 升序）")
    private List<RouteStageVo> stages;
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
