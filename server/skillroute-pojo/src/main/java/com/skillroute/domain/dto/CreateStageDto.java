package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 阶段新增请求（B-B1-06）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "阶段新增请求")
public class CreateStageDto {

    /** 所属学科 ID（必填，须存在未删） */
    @NotNull(message = "所属学科 ID 不能为空")
    @Schema(description = "所属学科 ID（必填，须存在未删）")
    private Long subjectId;
    /** 阶段名称（必填，≤50，同学科内唯一） */
    @NotBlank(message = "阶段名称不能为空")
    @Size(max = 50, message = "阶段名称长度须不超过 50 字")
    @Schema(description = "阶段名称（必填，≤50，同学科内唯一）")
    private String stageName;
    /** 阶段描述（选填） */
    @Size(max = 500, message = "阶段描述长度须不超过 500 字")
    @Schema(description = "阶段描述（选填）")
    private String description;
}
