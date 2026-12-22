import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'

/** 角色列表项 / 详情（对齐接口 RoleItem） */
export interface RoleItem {
  id: string
  name: string
  description: string | null
  isBuiltin: boolean
  userCount: number
  permissionCodes: string[]
  createdAt: string
  updatedAt: string
}

/** 权限点字典中的单个权限点（A60） */
export interface PermissionItem {
  code: string
  actionKey: string
  actionName: string
  sortOrder: number
}

/** 权限点字典中的模块分组（A60） */
export interface PermissionModule {
  moduleKey: string
  moduleName: string
  permissions: PermissionItem[]
}

export interface PermissionDict {
  modules: PermissionModule[]
}

export interface RoleSavePayload {
  name: string
  description?: string
}

/** A55 角色列表 */
export function fetchRoles(params: { page: number; size: number }): Promise<PageResult<RoleItem>> {
  return request<PageResult<RoleItem>>({ url: '/admin/roles', method: 'get', params })
}

/** A56 新增角色 */
export function createRole(data: RoleSavePayload): Promise<RoleItem> {
  return request<RoleItem>({ url: '/admin/roles', method: 'post', data })
}

/** A57 编辑角色 */
export function updateRole(roleId: string, data: RoleSavePayload): Promise<RoleItem> {
  return request<RoleItem>({ url: `/admin/roles/${roleId}`, method: 'put', data })
}

/** A58 配置角色权限 */
export function updateRolePermissions(
  roleId: string,
  permissionCodes: string[],
): Promise<{ roleId: string; permissionCodes: string[] }> {
  return request<{ roleId: string; permissionCodes: string[] }>({
    url: `/admin/roles/${roleId}/permissions`,
    method: 'put',
    data: { permissionCodes },
  })
}

/** A59 删除角色 */
export function deleteRole(roleId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/roles/${roleId}`, method: 'delete' })
}

/** A60 权限点字典（按模块分组） */
export function fetchPermissionDict(): Promise<PermissionDict> {
  return request<PermissionDict>({ url: '/admin/permissions', method: 'get' })
}
