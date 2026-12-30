package com.skillroute.domain.vo;

import com.skillroute.enums.RouteJoinStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 路线加入/退出结果（C-A3-04/05 响应，student_route_rel 主体）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线加入/退出结果")
public class RouteJoinVo {

    /** 在学关系 ID */
    @Schema(description = "在学关系 ID")
    private Long id;
    /** 学员 ID */
    @Schema(description = "学员 ID")
    private Long studentId;
    /** 路线 ID */
    @Schema(description = "路线 ID")
    private Long routeId;
    /** 状态：1=在学 2=已退出 */
    @Schema(description = "状态：1=在学 2=已退出")
    private RouteJoinStatus status;
    /** 加入时间（UTC，最近一次加入） */
    @Schema(description = "加入时间（UTC，最近一次加入）")
    private LocalDateTime joinTime;
    /** 退出时间（UTC，未退出为 NULL） */
    @Schema(description = "退出时间（UTC，未退出为 NULL）")
    private LocalDateTime exitTime;
}
