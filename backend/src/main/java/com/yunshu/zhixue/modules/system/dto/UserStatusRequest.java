package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * A52 启用 / 禁用系统用户请求体。
 */
@Data
public class UserStatusRequest {

    @NotBlank(message = "请选择状态")
    @Pattern(regexp = "^(enabled|disabled)$", message = "状态只能为 enabled 或 disabled")
    private String status;
}
