package com.yunshu.zhixue.modules.studentadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * A46 启用 / 禁用学员请求体。
 */
@Data
public class StudentStatusRequest {

    @NotBlank(message = "请选择账号状态")
    @Pattern(regexp = "^(enabled|disabled)$", message = "账号状态只能为 enabled 或 disabled")
    private String status;
}
