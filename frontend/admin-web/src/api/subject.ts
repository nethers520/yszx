import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'

/** 内容上下架状态：on=上架，off=下架 */
export type ContentStatus = 'on' | 'off'

/** 学科列表项 / 详情（对齐接口 SubjectAdminItem） */
export interface SubjectItem {
  id: string
  name: string
  /** 图标（Emoji，选填，未填为 null） */
  icon: string | null
  interviewDrawCount: number
  sortOrder: number
  status: ContentStatus
  stageCount: number
  routeCount: number
  createdAt: string
  updatedAt: string
}

export interface SubjectQuery {
  keyword?: string
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface SubjectSavePayload {
  name: string
  /** 图标（Emoji，选填，不传或 null 表示清空） */
  icon?: string | null
  /** 新增可选（默认 5）；编辑必填 */
  interviewDrawCount?: number | null
  sortOrder: number
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
}

/** A67 学科管理全局统计（不区分上下架） */
export interface SubjectStats {
  subjectTotal: number
  subjectWithStageCount: number
  stageTotal: number
  questionTotal: number
}

/** A67 学科管理全局统计 */
export function fetchSubjectStats(): Promise<SubjectStats> {
  return request<SubjectStats>({ url: '/admin/subjects/stats', method: 'get' })
}

/** A07 学科列表 */
export function fetchSubjects(params: SubjectQuery): Promise<PageResult<SubjectItem>> {
  return request<PageResult<SubjectItem>>({ url: '/admin/subjects', method: 'get', params })
}

/** A09 学科详情；silent=true 时不弹出全局错误提示（仅用于补充展示学科名称等非关键信息） */
export function fetchSubjectDetail(subjectId: string, silent = false): Promise<SubjectItem> {
  return request<SubjectItem>({ url: `/admin/subjects/${subjectId}`, method: 'get', silent })
}

/** A08 新增学科 */
export function createSubject(data: SubjectSavePayload): Promise<SubjectItem> {
  return request<SubjectItem>({ url: '/admin/subjects', method: 'post', data })
}

/** A10 编辑学科 */
export function updateSubject(subjectId: string, data: SubjectSavePayload): Promise<SubjectItem> {
  return request<SubjectItem>({ url: `/admin/subjects/${subjectId}`, method: 'put', data })
}

/** A11 学科上架 / 下架 */
export function updateSubjectStatus(
  subjectId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/subjects/${subjectId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A12 删除学科 */
export function deleteSubject(subjectId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/subjects/${subjectId}`, method: 'delete' })
}
