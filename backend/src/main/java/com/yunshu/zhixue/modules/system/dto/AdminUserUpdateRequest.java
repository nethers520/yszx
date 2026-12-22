package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * A51 编辑系统用户请求体（账号不可修改，不在此定义）。
 */
@Data
public class AdminUserUpdateRequest {

    @NotBlank(message = "请输入姓名")
    @Size(max = 30, message = "姓名长度不能超过 30 个字符")
    private String name;

    @NotEmpty(message = "请至少选择一个角色")
    private List<Long> roleIds;

    @NotBlank(message = "请选择状态")
    @Pattern(regexp = "^(enabled|disabled)$", message = "状态只能为 enabled 或 disabled")
    private String status;
}
