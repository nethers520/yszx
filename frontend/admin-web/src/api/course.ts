import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ContentStatus } from '@/api/subject'

/** 课程所属学科简要信息 */
export interface CourseSubjectRef {
  id: string
  name: string
}

/** 课程列表项 / 详情（对齐接口 CourseAdminItem） */
export interface CourseItem {
  id: string
  name: string
  /** 所属学科（可多个） */
  subjects: CourseSubjectRef[]
  bvId: string
  videoUrl: string
  coverImageUrl: string | null
  upName: string | null
  duration: string | null
  description: string | null
  sortOrder: number
  status: ContentStatus
  createdAt: string
  updatedAt: string
}

export interface CourseQuery {
  keyword?: string
  subjectId?: string
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface CourseSavePayload {
  /** 所属学科 ID 列表（至少 1 个） */
  subjectIds: string[]
  name: string
  /** B 站视频链接或 BV 号（服务端解析规范化为 12 位 bv_id） */
  link: string
  coverImageUrl?: string | null
  upName?: string | null
  duration?: string | null
  description?: string | null
  sortOrder: number
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
}

/** 批量导入失败明细 */
export interface CourseImportFailure {
  rowNumber: number
  courseName: string
  reason: string
}

/** A68 批量导入结果 */
export interface CourseImportResult {
  totalCount: number
  successCount: number
  failCount: number
  failures: CourseImportFailure[]
}

/** A25 课程列表 */
export function fetchCourses(params: CourseQuery): Promise<PageResult<CourseItem>> {
  return request<PageResult<CourseItem>>({ url: '/admin/courses', method: 'get', params })
}

/** A27 课程详情 */
export function fetchCourseDetail(courseId: string): Promise<CourseItem> {
  return request<CourseItem>({ url: `/admin/courses/${courseId}`, method: 'get' })
}

/** A26 新增课程 */
export function createCourse(data: CourseSavePayload): Promise<CourseItem> {
  return request<CourseItem>({ url: '/admin/courses', method: 'post', data })
}

/** A28 编辑课程 */
export function updateCourse(courseId: string, data: CourseSavePayload): Promise<CourseItem> {
  return request<CourseItem>({ url: `/admin/courses/${courseId}`, method: 'put', data })
}

/** A29 课程上架 / 下架 */
export function updateCourseStatus(
  courseId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/courses/${courseId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A30 删除课程 */
export function deleteCourse(courseId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/courses/${courseId}`, method: 'delete' })
}

/** A68 批量导入课程（Excel 文件） */
export function importCourses(file: File): Promise<CourseImportResult> {
  const formData = new FormData()
  formData.append('file', file)
  return request<CourseImportResult>({
    url: '/admin/courses/import',
    method: 'post',
    data: formData,
    timeout: 120000,
  })
}
