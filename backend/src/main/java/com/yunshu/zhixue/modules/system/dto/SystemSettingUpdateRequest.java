package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 保存系统设置请求体（仅内置超级管理员可调用）。
 */
@Data
public class SystemSettingUpdateRequest {

    @NotBlank(message = "请输入平台名称")
    @Size(max = 50, message = "平台名称长度不能超过 50 个字符")
    private String platformName;

    @Size(max = 255, message = "平台描述长度不能超过 255 个字符")
    private String platformDescription;

    @Size(max = 500, message = "Logo 图片地址长度不能超过 500 个字符")
    private String logoUrl;

    @Size(max = 500, message = "默认头像地址长度不能超过 500 个字符")
    private String defaultAvatarUrl;
}
