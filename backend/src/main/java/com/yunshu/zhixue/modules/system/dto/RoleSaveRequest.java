package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * A56 / A57 角色新增与编辑请求体。
 */
@Data
public class RoleSaveRequest {

    @NotBlank(message = "请输入角色名称")
    @Size(max = 30, message = "角色名称长度不能超过 30 个字符")
    private String name;

    @Size(max = 200, message = "描述长度不能超过 200 个字符")
    private String description;
}
