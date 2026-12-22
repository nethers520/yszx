import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'

/** 操作日志列表项（A61） */
export interface OperationLogItem {
  id: string
  operatorAccount: string
  operatorName: string
  module: string
  action: string
  target: string | null
  result: 'success' | 'failure'
  ip: string | null
  createdAt: string
}

/** 操作日志筛选条件（列表、导出共用） */
export interface OperationLogFilterParams {
  operator?: string
  module?: string
  action?: string
  /** 操作日期起（YYYY-MM-DD，Asia/Shanghai 自然日） */
  from?: string
  /** 操作日期止（YYYY-MM-DD，Asia/Shanghai 自然日） */
  to?: string
}

export interface OperationLogQuery extends OperationLogFilterParams {
  page: number
  size: number
}

/** A61 操作日志列表 */
export function fetchOperationLogs(params: OperationLogQuery): Promise<PageResult<OperationLogItem>> {
  return request<PageResult<OperationLogItem>>({ url: '/admin/operation-logs', method: 'get', params })
}

/** A64 导出操作日志（仅内置超级管理员）：按筛选条件导出 CSV 文件流 */
export function exportOperationLogs(params: OperationLogFilterParams): Promise<Blob> {
  return request<Blob>({
    url: '/admin/operation-logs/export',
    method: 'get',
    params,
    responseType: 'blob',
    timeout: 60000,
  })
}

/** A65 批量删除操作日志（仅内置超级管理员） */
export function deleteOperationLogs(ids: string[]): Promise<{ deleted: number }> {
  return request<{ deleted: number }>({
    url: '/admin/operation-logs',
    method: 'delete',
    data: { ids },
  })
}

/** A66 一键删除全部操作日志（仅内置超级管理员） */
export function deleteAllOperationLogs(): Promise<{ deleted: number }> {
  return request<{ deleted: number }>({
    url: '/admin/operation-logs/all',
    method: 'delete',
  })
}
