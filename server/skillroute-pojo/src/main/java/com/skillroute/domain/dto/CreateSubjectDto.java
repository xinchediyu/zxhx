package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学科新增请求（B-B1-02）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学科新增请求")
public class CreateSubjectDto {

    /** 学科名称（必填，≤50，全局唯一） */
    @NotBlank(message = "学科名称不能为空")
    @Size(max = 50, message = "学科名称长度须不超过 50 字")
    @Schema(description = "学科名称（必填，≤50，全局唯一）")
    private String subjectName;
    /** 学科描述（选填） */
    @Size(max = 500, message = "学科描述长度须不超过 500 字")
    @Schema(description = "学科描述（选填）")
    private String description;
    /** 状态（选填 draft/published，默认 draft） */
    @Pattern(regexp = "draft|published", message = "状态仅允许 draft/published")
    @Schema(description = "状态（选填 draft/published，默认 draft）")
    private String status;
}
