package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 失效检测结果（B-B2-08 响应）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "失效检测结果")
public class RecheckVo {

    /** 视频 ID */
    @Schema(description = "视频 ID")
    private Long id;
    /** 检测后状态：normal=正常 invalid=已失效 */
    @Schema(description = "检测后状态：normal/invalid")
    private String videoStatus;
    /** 最近检测时间（UTC） */
    @Schema(description = "最近检测时间（UTC）")
    private LocalDateTime lastCheckAt;
}
