package com.skillroute.domain.vo;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 内容状态流转结果（B-B1-23 响应）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "内容状态流转结果")
public class ContentStatusVo {

    /** 内容 ID */
    @Schema(description = "内容 ID")
    private Long id;
    /** 内容类型：subject/stage/course/knowledge-point/route */
    @Schema(description = "内容类型：subject/stage/course/knowledge-point/route")
    private String type;
    /** 流转后状态：published/offline */
    @Schema(description = "流转后状态：published/offline")
    private ContentStatus status;
    /** 更新时间（UTC） */
    @Schema(description = "更新时间（UTC）")
    private LocalDateTime updateTime;
}
