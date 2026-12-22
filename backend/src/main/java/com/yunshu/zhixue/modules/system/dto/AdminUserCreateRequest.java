package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * A50 新增系统用户请求体。
 */
@Data
public class AdminUserCreateRequest {

    @NotBlank(message = "请输入账号")
    @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "账号仅允许字母、数字、下划线，3～20 位")
    private String account;

    @NotBlank(message = "请输入姓名")
    @Size(max = 30, message = "姓名长度不能超过 30 个字符")
    private String name;

    @NotBlank(message = "请输入初始密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,20}$", message = "密码需为 6～20 位，且至少包含字母和数字")
    private String password;

    /** 角色 ID 列表（至少 1 个，且均须存在） */
    @NotEmpty(message = "请至少选择一个角色")
    private List<Long> roleIds;

    /** 状态：enabled / disabled，不传默认 enabled */
    @Pattern(regexp = "^(enabled|disabled)$", message = "状态只能为 enabled 或 disabled")
    private String status;
}
