package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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
    @NotBlank(message = "目标状态不能为空")
    @Pattern(regexp = "published|offline", message = "目标状态仅允许 published/offline")
    @Schema(description = "目标状态（必填 published/offline）")
    private String targetStatus;
}
