import axios, { type AxiosError, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse, FieldError } from '@/types/api'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 为 true 时不弹出全局错误提示，由调用方自行处理 */
    silent?: boolean
  }
}

/** 统一接口错误对象：HTTP 状态码 + 业务错误码 + 字段级错误明细 */
export class ApiError extends Error {
  readonly code: string
  readonly status: number
  readonly errors: FieldError[]

  constructor(message: string, code: string, status: number, errors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.status = status
    this.errors = errors
  }
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
})

http.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }
  return config
})

function showError(error: ApiError, config?: AxiosRequestConfig): void {
  if (config?.silent) {
    return
  }
  const reasons = (error.errors ?? []).map((item) => item.reason).filter(Boolean)
  ElMessage.error(reasons.length > 0 ? reasons.join('；') : error.message || '请求失败，请稍后重试')
}

function toApiError(status: number, body?: ApiResponse<unknown>): ApiError {
  if (body && body.code && body.code !== 'OK') {
    return new ApiError(body.message || '请求失败', body.code, status, body.errors ?? [])
  }
  if (status === 0) {
    return new ApiError('网络异常，请检查网络连接', 'NETWORK_ERROR', 0)
  }
  return new ApiError('请求失败，请稍后重试', 'UNKNOWN_ERROR', status)
}

/** 401 时清除登录态并跳转登录页（前端仅为导航体验，真正的认证由后端执行） */
function handleUnauthorized(): void {
  const authStore = useAuthStore()
  authStore.clearAuth()
  const current = router.currentRoute.value
  if (!current.meta.public) {
    void router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
}

http.interceptors.response.use(
  (response: AxiosResponse) => {
    // 文件流响应（如 CSV 导出）直接返回原始数据
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const body = response.data as ApiResponse<unknown>
    if (body && body.code === 'OK') {
      return body.data
    }
    const error = toApiError(response.status, body)
    showError(error, response.config)
    return Promise.reject(error)
  },
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status ?? 0
    const apiError = toApiError(status, error.response?.data)
    if (status === 401) {
      handleUnauthorized()
    }
    showError(apiError, error.config)
    return Promise.reject(apiError)
  },
)

/**
 * 统一请求方法：已解包统一响应结构，直接返回业务数据 data。
 * 示例：const page = await request<PageResult<SubjectItem>>({ url: '/admin/subjects', params })
 */
export function request<T>(config: AxiosRequestConfig): Promise<T> {
  // 响应拦截器已解包统一响应结构，因此这里的返回类型是业务数据 T
  return http.request(config) as unknown as Promise<T>
}

export default http
