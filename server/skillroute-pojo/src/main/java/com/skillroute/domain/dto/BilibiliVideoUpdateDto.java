package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * B 站视频修改请求（B-B2-03，bv_code 不可改，设计口径）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频修改请求")
public class BilibiliVideoUpdateDto {

    /** 视频名称（选填，手工修正元数据） */
    @Size(max = 200, message = "视频名称长度须不超过 200 字")
    @Schema(description = "视频名称（选填，手工修正元数据）")
    private String title;
}
