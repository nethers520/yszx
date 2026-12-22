package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.system.dto.SystemSettingUpdateRequest;
import com.yunshu.zhixue.modules.system.service.SystemSettingsService;
import com.yunshu.zhixue.modules.system.vo.SystemSettingVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统设置接口（管理端，仅内置超级管理员可访问）。
 */
@Tag(name = "系统设置（仅内置超级管理员）")
@RestController
@RequestMapping("/api/admin/system-settings")
@RequiredArgsConstructor
public class SystemSettingsController {

    private final SystemSettingsService systemSettingsService;

    /** 获取系统设置 */
    @Operation(summary = "获取系统设置")
    @GetMapping
    public ApiResponse<SystemSettingVO> get() {
        return ApiResponse.ok(systemSettingsService.getForAdmin(SecurityUtils.currentAdminId()));
    }

    /** 保存系统设置 */
    @Operation(summary = "保存系统设置")
    @PutMapping
    public ApiResponse<SystemSettingVO> update(@Valid @RequestBody SystemSettingUpdateRequest request,
                                               HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemSettingsService.update(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
