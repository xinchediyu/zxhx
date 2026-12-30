package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学科修改请求（B-B1-03，字段选填；状态变更另走 B-B1-23，设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学科修改请求")
public class UpdateSubjectDto {

    /** 学科名称（选填，改名走唯一校验） */
    @Size(max = 50, message = "学科名称长度须不超过 50 字")
    @Schema(description = "学科名称（选填，改名走唯一校验）")
    private String subjectName;
    /** 学科描述（选填） */
    @Size(max = 500, message = "学科描述长度须不超过 500 字")
    @Schema(description = "学科描述（选填）")
    private String description;
}
