import { request } from '@/utils/request'

/** 平台基础设置（系统设置） */
export interface PlatformSettings {
  platformName: string
  platformDescription: string | null
  logoUrl: string | null
  defaultAvatarUrl: string | null
  updatedAt?: string | null
}

export interface PlatformSettingsUpdatePayload {
  platformName: string
  platformDescription: string | null
  logoUrl: string | null
  defaultAvatarUrl: string | null
}

/** 公共读取平台设置（免登录，用于登录页 / 学员端外壳 / 浏览器标题） */
export function fetchPublicSettings(): Promise<PlatformSettings> {
  return request<PlatformSettings>({ url: '/public/settings', method: 'get', silent: true })
}

/** 管理端读取系统设置（仅内置超级管理员） */
export function fetchAdminSettings(): Promise<PlatformSettings> {
  return request<PlatformSettings>({ url: '/admin/system-settings', method: 'get', silent: true })
}

/** 管理端保存系统设置（仅内置超级管理员） */
export function updateAdminSettings(data: PlatformSettingsUpdatePayload): Promise<PlatformSettings> {
  return request<PlatformSettings>({ url: '/admin/system-settings', method: 'put', data })
}
