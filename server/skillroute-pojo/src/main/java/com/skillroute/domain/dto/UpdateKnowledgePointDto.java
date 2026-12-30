package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识点修改请求（B-B1-16，层级与学科不可改，设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识点修改请求")
public class UpdateKnowledgePointDto {

    /** 知识点名称（选填，同学科同级内唯一） */
    @Size(max = 50, message = "知识点名称长度须不超过 50 字")
    @Schema(description = "知识点名称（选填，同学科同级内唯一）")
    private String kpName;
    /** 知识点描述（选填） */
    @Size(max = 500, message = "知识点描述长度须不超过 500 字")
    @Schema(description = "知识点描述（选填）")
    private String description;
    /** 状态（选填 draft/published/offline，知识点修改可直接改状态，04 口径） */
    @Pattern(regexp = "draft|published|offline", message = "状态仅允许 draft/published/offline")
    @Schema(description = "状态（选填 draft/published/offline）")
    private String status;
}
