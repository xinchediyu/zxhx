package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 阶段修改请求（B-B1-07，字段选填；subject_id 不可改，设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "阶段修改请求")
public class UpdateStageDto {

    /** 阶段名称（选填，同学科内唯一） */
    @Size(max = 50, message = "阶段名称长度须不超过 50 字")
    @Schema(description = "阶段名称（选填，同学科内唯一）")
    private String stageName;
    /** 阶段描述（选填） */
    @Size(max = 500, message = "阶段描述长度须不超过 500 字")
    @Schema(description = "阶段描述（选填）")
    private String description;
}
