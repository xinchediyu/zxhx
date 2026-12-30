package com.skillroute.domain.query;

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

    /** 状态筛选：joined/exited/all（默认 all） */
    @Schema(description = "状态筛选：joined/exited/all（默认 all）")
    private String status;
    /** 页码（从 1 起，默认 1） */
    @Schema(description = "页码（从 1 起，默认 1）")
    private Long page = 1L;
    /** 页大小（默认 10，上限 100） */
    @Schema(description = "页大小（默认 10，上限 100）")
    private Long pageSize = 10L;
}
