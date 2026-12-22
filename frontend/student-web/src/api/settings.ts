import { request } from '@/utils/request'

/** 平台基础设置（系统设置中的公开字段） */
export interface PlatformSettings {
  platformName: string
  platformDescription: string | null
  logoUrl: string | null
  defaultAvatarUrl: string | null
}

/** 公共读取平台设置（免登录） */
export function fetchPublicSettings(): Promise<PlatformSettings> {
  return request<PlatformSettings>({ url: '/public/settings', method: 'get', silent: true })
}
