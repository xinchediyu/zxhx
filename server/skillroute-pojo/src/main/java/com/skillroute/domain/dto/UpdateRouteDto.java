package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 路线修改请求（B-B1-21，stages 传入=全量覆盖编排，设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "路线修改请求")
public class UpdateRouteDto {

    /** 路线名称（选填，全局唯一） */
    @Size(max = 100, message = "路线名称长度须不超过 100 字")
    @Schema(description = "路线名称（选填，全局唯一）")
    private String routeName;
    /** 路线说明（选填） */
    @Schema(description = "路线说明（选填）")
    private String description;
    /** 路线封面 URL（选填） */
    @Size(max = 500, message = "封面 URL 长度须不超过 500 字")
    @Schema(description = "路线封面 URL（选填）")
    private String coverUrl;
    /** 阶段编排（选填，传入=全量覆盖，≤20，sort_order 不重复） */
    @Size(max = 20, message = "阶段编排数须不超过 20 个")
    @Valid
    @Schema(description = "阶段编排（选填，传入=全量覆盖，≤20，sort_order 不重复）")
    private List<RouteStageItemDto> stages;
}
