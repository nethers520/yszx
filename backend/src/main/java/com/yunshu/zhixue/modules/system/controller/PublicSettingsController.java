package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.modules.system.service.SystemSettingsService;
import com.yunshu.zhixue.modules.system.vo.PublicSettingsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公共接口：平台基础设置（免登录读取）。
 */
@Tag(name = "公共接口")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicSettingsController {

    private final SystemSettingsService systemSettingsService;

    /** 获取平台基础设置（登录页、学员端外壳与浏览器标题使用） */
    @Operation(summary = "获取平台基础设置（公开）")
    @GetMapping("/settings")
    public ApiResponse<PublicSettingsVO> settings() {
        return ApiResponse.ok(systemSettingsService.getPublic());
    }
}
