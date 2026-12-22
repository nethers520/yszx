package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.modules.system.service.RoleService;
import com.yunshu.zhixue.modules.system.vo.PermissionDictVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * B10 权限点字典接口（A60）。
 */
@Tag(name = "B10 角色与权限管理")
@RestController
@RequestMapping("/api/admin/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final RoleService roleService;

    /** A60 权限点字典（按模块分组，不分页） */
    @Operation(summary = "权限点字典")
    @PreAuthorize("hasAuthority('role:view')")
    @GetMapping
    public ApiResponse<PermissionDictVO> dict() {
        return ApiResponse.ok(roleService.permissionDict());
    }
}
