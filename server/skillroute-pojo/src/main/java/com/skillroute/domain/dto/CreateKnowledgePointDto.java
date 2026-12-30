package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点新增请求（B-B1-15，固定两级挂学科，DQ-6）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识点新增请求")
public class CreateKnowledgePointDto {

    /** 所属学科 ID（必填，须存在未删） */
    @NotNull(message = "所属学科 ID 不能为空")
    @Schema(description = "所属学科 ID（必填，须存在未删）")
    private Long subjectId;
    /** 父级 ID（必填；kp_level=1 时传 0，kp_level=2 时须为同学科一级点） */
    @NotNull(message = "父级 ID 不能为空")
    @Schema(description = "父级 ID（必填；kp_level=1 时传 0，kp_level=2 时须为同学科一级点）")
    private Long parentId;
    /** 知识点名称（必填，≤50） */
    @NotBlank(message = "知识点名称不能为空")
    @Size(max = 50, message = "知识点名称长度须不超过 50 字")
    @Schema(description = "知识点名称（必填，≤50）")
    private String kpName;
    /** 层级（必填 1/2：1=知识域 2=最小标签） */
    @NotNull(message = "层级不能为空")
    @Min(value = 1, message = "层级仅允许 1/2")
    @Max(value = 2, message = "层级仅允许 1/2")
    @Schema(description = "层级（必填 1/2：1=知识域 2=最小标签）")
    private Integer kpLevel;
    /** 知识点描述（选填） */
    @Size(max = 500, message = "知识点描述长度须不超过 500 字")
    @Schema(description = "知识点描述（选填）")
    private String description;
}
