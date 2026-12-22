package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.system.dto.AdminLoginRequest;
import com.yunshu.zhixue.modules.system.service.AdminAuthService;
import com.yunshu.zhixue.modules.system.vo.AdminLoginVO;
import com.yunshu.zhixue.modules.system.vo.AdminMeVO;
import com.yunshu.zhixue.modules.system.vo.LogoutVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * B1 后台认证接口（A01～A03）。
 */
@Tag(name = "B1 后台认证")
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    /** A01 后台登录 */
    @Operation(summary = "后台登录")
    @PostMapping("/login")
    public ApiResponse<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request,
                                           HttpServletRequest httpRequest) {
        return ApiResponse.ok(adminAuthService.login(request, IpUtils.getClientIp(httpRequest)));
    }

    /** A02 后台退出登录 */
    @Operation(summary = "后台退出登录")
    @PostMapping("/logout")
    public ApiResponse<LogoutVO> logout() {
        adminAuthService.logout(SecurityUtils.currentUser());
        return ApiResponse.ok(new LogoutVO(true));
    }

    /** A03 当前登录用户与权限点 */
    @Operation(summary = "当前登录用户与权限")
    @GetMapping("/me")
    public ApiResponse<AdminMeVO> me() {
        return ApiResponse.ok(adminAuthService.me(SecurityUtils.currentAdminId()));
    }
}
