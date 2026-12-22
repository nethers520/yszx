package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.system.dto.AdminUserCreateRequest;
import com.yunshu.zhixue.modules.system.dto.AdminUserUpdateRequest;
import com.yunshu.zhixue.modules.system.dto.ResetPasswordRequest;
import com.yunshu.zhixue.modules.system.dto.UserStatusRequest;
import com.yunshu.zhixue.modules.system.service.SystemUserService;
import com.yunshu.zhixue.modules.system.vo.AdminUserItemVO;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.ResetPasswordVO;
import com.yunshu.zhixue.modules.system.vo.UserStatusVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * B9 系统用户管理接口（A49～A54）。
 */
@Tag(name = "B9 系统用户管理")
@RestController
@RequestMapping("/api/admin/system-users")
@RequiredArgsConstructor
public class SystemUserController {

    private final SystemUserService systemUserService;

    /** A49 系统用户列表 */
    @Operation(summary = "系统用户列表")
    @PreAuthorize("hasAuthority('user:view')")
    @GetMapping
    public ApiResponse<PageResult<AdminUserItemVO>> list(@RequestParam(required = false) String keyword,
                                                         @Valid PageQuery pageQuery) {
        return ApiResponse.ok(systemUserService.list(keyword, pageQuery));
    }

    /** A50 新增系统用户 */
    @Operation(summary = "新增系统用户")
    @PreAuthorize("hasAuthority('user:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<AdminUserItemVO>> create(@Valid @RequestBody AdminUserCreateRequest request,
                                                               HttpServletRequest httpRequest) {
        AdminUserItemVO data = systemUserService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A51 编辑系统用户 */
    @Operation(summary = "编辑系统用户")
    @PreAuthorize("hasAuthority('user:edit')")
    @PutMapping("/{userId}")
    public ApiResponse<AdminUserItemVO> update(@PathVariable Long userId,
                                               @Valid @RequestBody AdminUserUpdateRequest request,
                                               HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemUserService.update(userId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A52 启用 / 禁用系统用户 */
    @Operation(summary = "启用/禁用系统用户")
    @PreAuthorize("hasAuthority('user:toggle')")
    @PatchMapping("/{userId}/status")
    public ApiResponse<UserStatusVO> updateStatus(@PathVariable Long userId,
                                                  @Valid @RequestBody UserStatusRequest request,
                                                  HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemUserService.updateStatus(userId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A53 重置系统用户密码 */
    @Operation(summary = "重置系统用户密码")
    @PreAuthorize("hasAuthority('user:reset')")
    @PutMapping("/{userId}/password")
    public ApiResponse<ResetPasswordVO> resetPassword(@PathVariable Long userId,
                                                      @Valid @RequestBody ResetPasswordRequest request,
                                                      HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemUserService.resetPassword(userId, request.getNewPassword(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A54 删除系统用户 */
    @Operation(summary = "删除系统用户")
    @PreAuthorize("hasAuthority('user:delete')")
    @DeleteMapping("/{userId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long userId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemUserService.delete(userId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
