package com.skillroute.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * C-A1-05 修改个人信息请求：仅可改 username/email/gender 三字段，均选填。
 * email 空串表示解绑邮箱（落库 null）；gender 仅 male/female（2027-01-01 拍板去掉保密）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileDto {

    /** 登录账号（选填，5~50 全局唯一；缺省不修改） */
    @Schema(description = "登录账号（选填，5~50 全局唯一；缺省不修改）")
    @Size(min = 5, max = 50, message = "账号长度须为 5-50 位")
    private String username;

    /** 邮箱（选填，全局唯一；空串=解绑，缺省不修改） */
    @Schema(description = "邮箱（选填，全局唯一；空串=解绑，缺省不修改）")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100 位")
    private String email;

    /** 性别（选填，仅 male/female；缺省不修改） */
    @Schema(description = "性别（选填，仅 male/female；缺省不修改）")
    @Pattern(regexp = "male|female", message = "性别只能选择男或女")
    private String gender;
}
