package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * A01 后台登录请求体。
 */
@Data
public class AdminLoginRequest {

    @NotBlank(message = "请输入账号")
    @Size(max = 20, message = "账号长度不能超过 20 个字符")
    private String account;

    @NotBlank(message = "请输入密码")
    @Size(max = 50, message = "密码长度不能超过 50 个字符")
    private String password;
}
