package com.skillroute.domain.query;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学科列表查询条件（B-B1-01，04 §2.3 分页约定）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学科列表查询条件")
public class SubjectQuery {

    /** 状态筛选：1=草稿/2=已发布/3=已下线（选填） */
    @Schema(description = "状态筛选：1=草稿/2=已发布/3=已下线（选填）")
    private ContentStatus status;
    /** 关键词（匹配 subject_name，选填） */
    @Schema(description = "关键词（匹配 subject_name，选填）")
    private String keyword;
    /** 页码（从 1 起，默认 1） */
    @Schema(description = "页码（从 1 起，默认 1）")
    private Long page = 1L;
    /** 页大小（默认 10，上限 100） */
    @Schema(description = "页大小（默认 10，上限 100）")
    private Long pageSize = 10L;
}
