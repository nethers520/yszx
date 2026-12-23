import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ContentStatus } from '@/api/subject'

/** 引用阶段的学习路线简要信息 */
export interface RouteRef {
  id: string
  name: string
}

/** 阶段列表项 / 详情（对齐接口 StageAdminItem） */
export interface StageItem {
  id: string
  subjectId: string
  name: string
  sortOrder: number
  status: ContentStatus
  courseCount: number
  questionCount: number
  referencedRoutes: RouteRef[]
  createdAt: string
  updatedAt: string
}

export interface StageQuery {
  keyword?: string
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface StageSavePayload {
  name: string
  sortOrder: number
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
}

/** A13 阶段列表 */
export function fetchStages(subjectId: string, params: StageQuery): Promise<PageResult<StageItem>> {
  return request<PageResult<StageItem>>({ url: `/admin/subjects/${subjectId}/stages`, method: 'get', params })
}

/** A14 新增阶段 */
export function createStage(subjectId: string, data: StageSavePayload): Promise<StageItem> {
  return request<StageItem>({ url: `/admin/subjects/${subjectId}/stages`, method: 'post', data })
}

/** A15 编辑阶段 */
export function updateStage(stageId: string, data: StageSavePayload): Promise<StageItem> {
  return request<StageItem>({ url: `/admin/stages/${stageId}`, method: 'put', data })
}

/** A16 阶段上架 / 下架 */
export function updateStageStatus(
  stageId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/stages/${stageId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A17 删除阶段 */
export function deleteStage(stageId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/stages/${stageId}`, method: 'delete' })
}
