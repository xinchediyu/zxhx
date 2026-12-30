package com.skillroute.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skillroute.enums.RouteJoinStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 学员-路线在学关系（表 student_route_rel，FR-ROUTE-08，退出进度保留）。
 */
@TableName("student_route_rel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学员-路线在学关系")
public class StudentRouteRel {

    /** 主键 ID（自增） */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键 ID（自增）")
    private Long id;
    /** 学员 ID（逻辑关联 student.id） */
    @Schema(description = "学员 ID（逻辑关联 student.id）")
    private Long studentId;
    /** 路线 ID（逻辑关联 route.id） */
    @Schema(description = "路线 ID（逻辑关联 route.id）")
    private Long routeId;
    /** 在学状态：1=在学 2=已退出（进度保留，可重新加入，RouteJoinStatus） */
    @Schema(description = "在学状态：1=在学 2=已退出（进度保留，可重新加入）")
    private RouteJoinStatus status;
    /** 加入时间（UTC，最近一次加入） */
    @Schema(description = "加入时间（UTC，最近一次加入）")
    private LocalDateTime joinTime;
    /** 退出时间（UTC，未退出为 NULL，重新加入清空） */
    @Schema(description = "退出时间（UTC，未退出为 NULL，重新加入清空）")
    private LocalDateTime exitTime;
    /** 创建时间（UTC） */
    @Schema(description = "创建时间（UTC）")
    private LocalDateTime createTime;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
