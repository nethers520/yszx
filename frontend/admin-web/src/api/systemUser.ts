import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'

/** 账号状态：enabled=启用，disabled=禁用 */
export type AccountStatus = 'enabled' | 'disabled'

export interface AdminRoleItem {
  id: string
  name: string
}

/** 系统用户列表项 / 详情（对齐接口 AdminUserItem） */
export interface AdminUserItem {
  id: string
  account: string
  name: string
  isBuiltin: boolean
  status: AccountStatus
  roles: AdminRoleItem[]
  createdAt: string
  lastLoginAt: string | null
}

export interface SystemUserQuery {
  keyword?: string
  page: number
  size: number
}

export interface CreateSystemUserPayload {
  account: string
  name: string
  password: string
  roleIds: string[]
  status?: AccountStatus
}

export interface UpdateSystemUserPayload {
  name: string
  roleIds: string[]
  status: AccountStatus
}

/** A49 系统用户列表 */
export function fetchSystemUsers(params: SystemUserQuery): Promise<PageResult<AdminUserItem>> {
  return request<PageResult<AdminUserItem>>({ url: '/admin/system-users', method: 'get', params })
}

/** A50 新增系统用户 */
export function createSystemUser(data: CreateSystemUserPayload): Promise<AdminUserItem> {
  return request<AdminUserItem>({ url: '/admin/system-users', method: 'post', data })
}

/** A51 编辑系统用户 */
export function updateSystemUser(userId: string, data: UpdateSystemUserPayload): Promise<AdminUserItem> {
  return request<AdminUserItem>({ url: `/admin/system-users/${userId}`, method: 'put', data })
}

/** A52 启用 / 禁用系统用户 */
export function updateSystemUserStatus(userId: string, status: AccountStatus): Promise<{ id: string; status: AccountStatus }> {
  return request<{ id: string; status: AccountStatus }>({
    url: `/admin/system-users/${userId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A53 重置系统用户密码 */
export function resetSystemUserPassword(userId: string, newPassword: string): Promise<{ reset: boolean }> {
  return request<{ reset: boolean }>({
    url: `/admin/system-users/${userId}/password`,
    method: 'put',
    data: { newPassword },
  })
}

/** A54 删除系统用户 */
export function deleteSystemUser(userId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/system-users/${userId}`, method: 'delete' })
}
