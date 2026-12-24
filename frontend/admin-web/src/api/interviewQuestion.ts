import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { BatchDeleteResult } from '@/types/api'

/** 面试题列表项（对齐接口 InterviewQuestionAdminListItem） */
export interface InterviewQuestionListItem {
  id: string
  subjectId: string
  subjectName: string
  content: string
  updatedAt: string
}

/** 面试题详情（对齐接口 InterviewQuestionAdminDetail） */
export interface InterviewQuestionDetail {
  id: string
  subjectId: string
  subjectName: string
  content: string
  images: string[]
  referencePoints: string
  scoringPoints: string
  createdAt: string
  updatedAt: string
}

export interface InterviewQuestionQuery {
  keyword?: string
  subjectId?: string
  page: number
  size: number
}

export interface InterviewQuestionSavePayload {
  subjectId: string
  content: string
  images?: string[]
  referencePoints: string
  scoringPoints: string
}

/** A37 面试题列表 */
export function fetchInterviewQuestions(
  params: InterviewQuestionQuery,
): Promise<PageResult<InterviewQuestionListItem>> {
  return request<PageResult<InterviewQuestionListItem>>({ url: '/admin/interview-questions', method: 'get', params })
}

/** A39 面试题详情 */
export function fetchInterviewQuestionDetail(questionId: string): Promise<InterviewQuestionDetail> {
  return request<InterviewQuestionDetail>({ url: `/admin/interview-questions/${questionId}`, method: 'get' })
}

/** A38 新增面试题 */
export function createInterviewQuestion(data: InterviewQuestionSavePayload): Promise<InterviewQuestionDetail> {
  return request<InterviewQuestionDetail>({ url: '/admin/interview-questions', method: 'post', data })
}

/** A40 编辑面试题 */
export function updateInterviewQuestion(
  questionId: string,
  data: InterviewQuestionSavePayload,
): Promise<InterviewQuestionDetail> {
  return request<InterviewQuestionDetail>({ url: `/admin/interview-questions/${questionId}`, method: 'put', data })
}

/** A42 删除面试题 */
export function deleteInterviewQuestion(questionId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/interview-questions/${questionId}`, method: 'delete' })
}

/** 面试题批量导入失败明细 */
export interface InterviewQuestionImportFailure {
  rowNumber: number
  content: string
  reason: string
}

/** A70 面试题批量导入结果 */
export interface InterviewQuestionImportResult {
  totalCount: number
  successCount: number
  failCount: number
  failures: InterviewQuestionImportFailure[]
}

/** A70 批量导入面试题（Excel 文件） */
export function importInterviewQuestions(file: File): Promise<InterviewQuestionImportResult> {
  const formData = new FormData()
  formData.append('file', file)
  return request<InterviewQuestionImportResult>({
    url: '/admin/interview-questions/import',
    method: 'post',
    data: formData,
    timeout: 120000,
  })
}

/** A73 批量删除面试题 */
export function batchDeleteInterviewQuestions(ids: string[]): Promise<BatchDeleteResult> {
  return request<BatchDeleteResult>({ url: '/admin/interview-questions/batch', method: 'delete', data: { ids } })
}
