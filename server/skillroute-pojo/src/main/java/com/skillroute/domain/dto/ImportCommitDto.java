package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量导入确认请求（B-B2-06）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "批量导入确认请求")
public class ImportCommitDto {

    /** 预检批次 ID（必填，预检返回，30 分钟内有效） */
    @NotBlank(message = "批次 ID 不能为空")
    @Schema(description = "预检批次 ID（必填，预检返回，30 分钟内有效）")
    private String batchId;
}
