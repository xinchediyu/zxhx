package com.skillroute.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 未登录占位（C-A2-01/C-A3-02/03 个性化字段的匿名应答结构，FR-AUTH-05）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "未登录占位")
public class LoginRequiredVo {

    /** 登录态标记（恒为 true） */
    @Schema(description = "登录态标记（恒为 true）")
    private boolean loginRequired = true;
}
