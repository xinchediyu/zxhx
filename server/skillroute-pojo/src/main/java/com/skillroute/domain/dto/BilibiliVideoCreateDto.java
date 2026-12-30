package com.skillroute.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * B 站视频手工录入请求（B-B2-02）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "B 站视频手工录入请求")
public class BilibiliVideoCreateDto {

    /** BV 号（必填，≤20，BV+10 位字母数字格式，唯一） */
    @NotBlank(message = "BV 号不能为空")
    @Size(max = 20, message = "BV 号长度须不超过 20 字")
    @Pattern(regexp = "^BV[0-9A-Za-z]{10}$", message = "BV 号格式不正确")
    @Schema(description = "BV 号（必填，BV+10 位字母数字，唯一）")
    private String bvCode;
    /** 视频名称（选填，默认取 B 站元数据） */
    @Size(max = 200, message = "视频名称长度须不超过 200 字")
    @Schema(description = "视频名称（选填，默认取 B 站元数据）")
    private String title;
}
