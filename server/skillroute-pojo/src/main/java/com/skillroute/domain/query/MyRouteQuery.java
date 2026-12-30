package com.skillroute.domain.query;

import com.skillroute.enums.RouteJoinStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的在学路线查询条件（C-A3-06，仅本人数据）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "我的在学路线查询条件")
public class MyRouteQuery {

    /** 状态筛选：1=在学 2=已退出（缺省=全部） */
    @Schema(description = "状态筛选：1=在学 2=已退出（缺省=全部）")
    private RouteJoinStatus status;
    /** 页码（从 1 起，默认 1） */
    @Schema(description = "页码（从 1 起，默认 1）")
    private Long page = 1L;
    /** 页大小（默认 10，上限 100） */
    @Schema(description = "页大小（默认 10，上限 100）")
    private Long pageSize = 10L;
}
