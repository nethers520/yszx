import { request } from '@/utils/request'

/** 角色简要信息（A01 / A03 响应中的 roles 元素） */
export interface AdminRole {
  id: string
  name: string
}

/** 系统用户信息（A01 / A03 响应中的 user，不含密码等敏感字段） */
export interface AdminUserInfo {
  id: string
  account: string
  name: string
  isBuiltin?: boolean
  roles?: AdminRole[]
}

export interface AdminLoginPayload {
  account: string
  password: string
}

export interface AdminLoginResult {
  token: string
  expiresAt: string
  user: AdminUserInfo
}

export interface AdminMeResult {
  user: AdminUserInfo
  permissions: string[]
}

export interface AdminLogoutResult {
  loggedOut: boolean
}

/** A01 后台登录（错误信息由登录页内联展示，不弹出全局提示） */
export function loginAdmin(data: AdminLoginPayload): Promise<AdminLoginResult> {
  return request<AdminLoginResult>({ url: '/admin/auth/login', method: 'post', data, silent: true })
}

/** A02 后台退出登录 */
export function logoutAdmin(): Promise<AdminLogoutResult> {
  return request<AdminLogoutResult>({ url: '/admin/auth/logout', method: 'post', silent: true })
}

/** A03 当前登录用户与权限点 */
export function fetchCurrentAdmin(): Promise<AdminMeResult> {
  return request<AdminMeResult>({ url: '/admin/auth/me', method: 'get', silent: true })
}
