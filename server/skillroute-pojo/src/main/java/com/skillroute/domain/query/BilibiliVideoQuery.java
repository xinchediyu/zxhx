package com.skillroute.domain.query;

import com.skillroute.enums.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * B 站视频列表查询条件（B-B2-01，04 §2.3 分页约定）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频列表查询条件")
public class BilibiliVideoQuery {

    /** 视频状态筛选：1=正常/2=已失效（选填） */
    @Schema(description = "视频状态筛选：1=正常/2=已失效（选填）")
    private VideoStatus videoStatus;
    /** 关键词（匹配标题或 BV 号，选填） */
    @Schema(description = "关键词（匹配标题或 BV 号，选填）")
    private String keyword;
    /** 页码（从 1 起，默认 1） */
    @Schema(description = "页码（从 1 起，默认 1）")
    private Long page = 1L;
    /** 页大小（默认 10，上限 100） */
    @Schema(description = "页大小（默认 10，上限 100）")
    private Long pageSize = 10L;
}
