package com.skillroute.domain.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * C 端路线列表查询条件（C-A3-01，仅 published 由服务端固定过滤）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "C 端路线列表查询条件")
public class StudentRouteQuery {

    /** 学科筛选（选填） */
    @Schema(description = "学科筛选（选填）")
    private Long subjectId;
    /** 关键词（匹配 route_name，选填） */
    @Schema(description = "关键词（匹配 route_name，选填）")
    private String keyword;
    /** 页码（从 1 起，默认 1） */
    @Schema(description = "页码（从 1 起，默认 1）")
    private Long page = 1L;
    /** 页大小（默认 10，上限 100） */
    @Schema(description = "页大小（默认 10，上限 100）")
    private Long pageSize = 10L;
}
