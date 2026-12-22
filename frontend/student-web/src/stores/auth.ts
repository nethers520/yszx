import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getStorage, removeStorage, setStorage } from '@/utils/storage'

/** 学员登录态本地存储键 */
export const AUTH_STORAGE_KEY = 'yszx_student_auth'

/** 学员个人信息（对应 StudentProfile 结构） */
export interface StudentProfile {
  id: string
  phoneMasked: string
  nickname: string
  avatarUrl: string | null
  createdAt: string
}

interface AuthPayload {
  token: string
  expiresAt: string
  student: StudentProfile
}

interface StoredAuth {
  token: string
  expiresAt: string
  student: StudentProfile | null
}

/** 学员端登录态（token、账号信息） */
export const useAuthStore = defineStore('auth', () => {
  const saved = getStorage<StoredAuth>(AUTH_STORAGE_KEY)

  const token = ref(saved?.token ?? '')
  const expiresAt = ref(saved?.expiresAt ?? '')
  const student = ref<StudentProfile | null>(saved?.student ?? null)

  const isLoggedIn = computed(
    () => !!token.value && !!expiresAt.value && new Date(expiresAt.value).getTime() > Date.now(),
  )

  function persist(): void {
    if (token.value) {
      setStorage(AUTH_STORAGE_KEY, { token: token.value, expiresAt: expiresAt.value, student: student.value })
    } else {
      removeStorage(AUTH_STORAGE_KEY)
    }
  }

  /** 登录 / 注册成功时写入登录态 */
  function setAuth(payload: AuthPayload): void {
    token.value = payload.token
    expiresAt.value = payload.expiresAt
    student.value = payload.student
    persist()
  }

  function setStudent(profile: StudentProfile): void {
    student.value = profile
    persist()
  }

  /** 退出登录 / 登录失效时清除登录态 */
  function clearAuth(): void {
    token.value = ''
    expiresAt.value = ''
    student.value = null
    removeStorage(AUTH_STORAGE_KEY)
  }

  return { token, expiresAt, student, isLoggedIn, setAuth, setStudent, clearAuth }
})
