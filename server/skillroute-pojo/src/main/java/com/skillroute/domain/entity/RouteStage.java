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
 * 路线-阶段编排（表 route_stage，03 内容域，有序引用、多路线可共享阶段）。
 */
@TableName("route_stage")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线-阶段编排")
public class RouteStage {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 路线 ID（逻辑关联 route.id） */
    @Schema(description = "路线 ID（逻辑关联 route.id）")
    private Long routeId;
    /** 阶段 ID（逻辑关联 stage.id，可被多条路线共享） */
    @Schema(description = "阶段 ID（逻辑关联 stage.id，可被多条路线共享）")
    private Long stageId;
    /** 阶段在路线内的顺序（升序） */
    @Schema(description = "阶段在路线内的顺序（升序）")
    private Integer sortOrder;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
}
