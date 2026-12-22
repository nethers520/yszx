import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getStorage, removeStorage, setStorage } from '@/utils/storage'
import { AUTH_BYPASS } from '@/config/auth'
import { fetchCurrentAdmin, loginAdmin, logoutAdmin, type AdminUserInfo } from '@/api/auth'

/** 管理后台登录态本地存储键 */
export const AUTH_STORAGE_KEY = 'yszx_admin_auth'

/** 当前登录的后台系统用户（含权限点集合） */
export interface AdminUser extends AdminUserInfo {
  permissions: string[]
}

interface StoredAuth {
  token: string
  expiresAt: string
  user: AdminUser | null
}

/**
 * 管理后台登录态与权限点。
 * 注意：前端权限点仅用于菜单 / 按钮显隐与路由导航控制，接口权限始终由后端强制校验。
 */
export const useAuthStore = defineStore('auth', () => {
  const saved = getStorage<StoredAuth>(AUTH_STORAGE_KEY)

  const token = ref(saved?.token ?? '')
  const expiresAt = ref(saved?.expiresAt ?? '')
  const user = ref<AdminUser | null>(saved?.user ?? null)

  const isLoggedIn = computed(
    () => !!token.value && !!expiresAt.value && new Date(expiresAt.value).getTime() > Date.now(),
  )

  /** 是否内置超级管理员（系统设置等仅内置超管可用的功能据此控制显隐与路由访问） */
  const isBuiltinAdmin = computed(() => AUTH_BYPASS || !!user.value?.isBuiltin)

  const permissions = computed<string[]>(() => user.value?.permissions ?? [])

  function persist(): void {
    if (token.value) {
      setStorage(AUTH_STORAGE_KEY, { token: token.value, expiresAt: expiresAt.value, user: user.value })
    } else {
      removeStorage(AUTH_STORAGE_KEY)
    }
  }

  /** 登录成功时写入登录态 */
  function setAuth(payload: { token: string; expiresAt: string; user: AdminUser }): void {
    token.value = payload.token
    expiresAt.value = payload.expiresAt
    user.value = payload.user
    persist()
  }

  function setUser(adminUser: AdminUser): void {
    user.value = adminUser
    persist()
  }

  function clearAuth(): void {
    token.value = ''
    expiresAt.value = ''
    user.value = null
    removeStorage(AUTH_STORAGE_KEY)
  }

  /**
   * 后台登录：调用 A01 获取 Token 与用户信息，再调用 A03 获取权限点集合。
   * 任一步骤失败均清理登录态并抛出错误，由登录页展示错误信息。
   */
  async function login(account: string, password: string): Promise<void> {
    const result = await loginAdmin({ account, password })
    token.value = result.token
    expiresAt.value = result.expiresAt
    user.value = { ...result.user, permissions: [] }
    persist()
    try {
      const me = await fetchCurrentAdmin()
      user.value = { ...me.user, permissions: me.permissions }
      persist()
    } catch (error) {
      clearAuth()
      throw error
    }
  }

  /** 刷新当前登录用户信息与权限点（编辑自己 / 配置包含自己的角色权限后调用） */
  async function refreshCurrentUser(): Promise<void> {
    if (!token.value) {
      return
    }
    const me = await fetchCurrentAdmin()
    user.value = { ...me.user, permissions: me.permissions }
    persist()
  }

  /** 后台退出登录：调用 A02 撤销服务端会话（失败时忽略），并清理本地登录态 */
  async function logout(): Promise<void> {
    try {
      if (token.value) {
        await logoutAdmin()
      }
    } catch {
      // 会话已失效或网络异常时仍需清理本地登录态
    } finally {
      clearAuth()
    }
  }

  function hasPermission(code: string): boolean {
    // 开发环境免登录预览模式：放开全部菜单 / 页面权限（后端接口权限不受影响，仍由后端校验）
    if (AUTH_BYPASS) {
      return true
    }
    return permissions.value.includes(code)
  }

  /** 多个权限点中满足任意一个即返回 true（用于 v-perm 指令传数组的场景） */
  function hasAnyPermission(codes: string[]): boolean {
    return codes.some((code) => hasPermission(code))
  }

  return {
    token,
    expiresAt,
    user,
    isLoggedIn,
    isBuiltinAdmin,
    permissions,
    setAuth,
    setUser,
    clearAuth,
    login,
    logout,
    refreshCurrentUser,
    hasPermission,
    hasAnyPermission,
  }
})
