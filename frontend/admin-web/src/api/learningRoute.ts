import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ContentStatus } from '@/api/subject'

/** 路线内课程项：sortOrder 为课程在路线内的顺序号 */
export interface RouteCourseItem {
  courseId: string
  name: string
  sortOrder: number
}

/** 学习路线列表项（对齐接口 RouteAdminItem） */
export interface RouteItem {
  id: string
  name: string
  /** 图标（Emoji，选填，未填为 null） */
  icon: string | null
  subjectId: string
  subjectName: string
  coverImageUrl: string | null
  sortOrder: number
  status: ContentStatus
  /** 路线内课程数 */
  courseCount: number
  createdAt: string
  updatedAt: string
}

/** 学习路线详情（对齐接口 RouteAdminDetail） */
export interface RouteDetail extends RouteItem {
  courses: RouteCourseItem[]
}

export interface RouteQuery {
  keyword?: string
  subjectId?: string
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface RouteSavePayload {
  name: string
  /** 图标（Emoji，选填，不传或 null 表示清空） */
  icon?: string | null
  subjectId: string
  coverImageUrl?: string | null
  sortOrder: number
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
}

/** A18 学习路线列表 */
export function fetchRoutes(params: RouteQuery): Promise<PageResult<RouteItem>> {
  return request<PageResult<RouteItem>>({ url: '/admin/learning-routes', method: 'get', params })
}

/** A20 学习路线详情 */
export function fetchRouteDetail(routeId: string): Promise<RouteDetail> {
  return request<RouteDetail>({ url: `/admin/learning-routes/${routeId}`, method: 'get' })
}

/** A19 新增学习路线 */
export function createRoute(data: RouteSavePayload): Promise<RouteDetail> {
  return request<RouteDetail>({ url: '/admin/learning-routes', method: 'post', data })
}

/** A21 编辑学习路线 */
export function updateRoute(routeId: string, data: RouteSavePayload): Promise<RouteDetail> {
  return request<RouteDetail>({ url: `/admin/learning-routes/${routeId}`, method: 'put', data })
}

/** A22 路线上架 / 下架 */
export function updateRouteStatus(
  routeId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/learning-routes/${routeId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A23 删除学习路线 */
export function deleteRoute(routeId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/learning-routes/${routeId}`, method: 'delete' })
}

/** A24 课程编排（整体替换，按数组顺序） */
export function arrangeRouteCourses(
  routeId: string,
  courseIds: string[],
): Promise<{ routeId: string; courses: RouteCourseItem[] }> {
  return request<{ routeId: string; courses: RouteCourseItem[] }>({
    url: `/admin/learning-routes/${routeId}/courses`,
    method: 'put',
    data: { courseIds },
  })
}
