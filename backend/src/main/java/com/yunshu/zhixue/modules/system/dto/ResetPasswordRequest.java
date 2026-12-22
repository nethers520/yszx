package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * A53 重置系统用户密码请求体。
 */
@Data
public class ResetPasswordRequest {

    @NotBlank(message = "请输入新密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,20}$", message = "新密码需为 6～20 位，且至少包含字母和数字")
    private String newPassword;
}
