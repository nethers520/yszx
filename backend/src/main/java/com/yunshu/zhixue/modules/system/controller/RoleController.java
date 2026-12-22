package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.system.dto.RolePermissionUpdateRequest;
import com.yunshu.zhixue.modules.system.dto.RoleSaveRequest;
import com.yunshu.zhixue.modules.system.service.RoleService;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.RoleItemVO;
import com.yunshu.zhixue.modules.system.vo.RolePermissionVO;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * B10 角色与权限管理接口（A55～A59）。
 */
@Tag(name = "B10 角色与权限管理")
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    /** A55 角色列表 */
    @Operation(summary = "角色列表")
    @PreAuthorize("hasAuthority('role:view')")
    @GetMapping
    public ApiResponse<PageResult<RoleItemVO>> list(@Valid PageQuery pageQuery) {
        return ApiResponse.ok(roleService.list(pageQuery));
    }

    /** A56 新增角色 */
    @Operation(summary = "新增角色")
    @PreAuthorize("hasAuthority('role:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<RoleItemVO>> create(@Valid @RequestBody RoleSaveRequest request,
                                                          HttpServletRequest httpRequest) {
        RoleItemVO data = roleService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A57 编辑角色 */
    @Operation(summary = "编辑角色")
    @PreAuthorize("hasAuthority('role:edit')")
    @PutMapping("/{roleId}")
    public ApiResponse<RoleItemVO> update(@PathVariable Long roleId,
                                          @Valid @RequestBody RoleSaveRequest request,
                                          HttpServletRequest httpRequest) {
        return ApiResponse.ok(roleService.update(roleId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A58 配置角色权限 */
    @Operation(summary = "配置角色权限")
    @PreAuthorize("hasAuthority('role:perm')")
    @PutMapping("/{roleId}/permissions")
    public ApiResponse<RolePermissionVO> updatePermissions(@PathVariable Long roleId,
                                                           @Valid @RequestBody RolePermissionUpdateRequest request,
                                                           HttpServletRequest httpRequest) {
        return ApiResponse.ok(roleService.updatePermissions(roleId, request.getPermissionCodes(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A59 删除角色 */
    @Operation(summary = "删除角色")
    @PreAuthorize("hasAuthority('role:delete')")
    @DeleteMapping("/{roleId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long roleId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(roleService.delete(roleId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
