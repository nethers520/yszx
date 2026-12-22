/** 统一响应结构（docs/design/04.API接口设计.md 2.3 节） */
export interface ApiResponse<T = unknown> {
  code: string
  message: string
  data: T
  errors?: FieldError[]
  timestamp: string
}

/** 参数校验错误明细 */
export interface FieldError {
  field: string
  reason: string
}

/** 统一分页结构 */
export interface PageResult<T> {
  list: T[]
  page: number
  size: number
  total: number
  totalPages: number
}
