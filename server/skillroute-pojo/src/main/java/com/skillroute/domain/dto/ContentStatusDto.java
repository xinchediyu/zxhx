package com.skillroute.domain.dto;

import com.skillroute.enums.ContentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 内容状态流转请求（B-B1-23，五类资源统一发布/下线）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "内容状态流转请求")
public class ContentStatusDto {

    /** 目标状态（必填 published/offline） */
    @NotNull(message = "目标状态不能为空")
    @Schema(description = "目标状态（必填 2=已发布/3=已下线）")
    private ContentStatus targetStatus;
}
