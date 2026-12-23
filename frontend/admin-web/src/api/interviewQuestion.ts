import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ContentStatus } from '@/api/subject'

/** 面试题列表项（对齐接口 InterviewQuestionAdminListItem） */
export interface InterviewQuestionListItem {
  id: string
  subjectId: string
  subjectName: string
  content: string
  status: ContentStatus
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
  status: ContentStatus
  createdAt: string
  updatedAt: string
}

export interface InterviewQuestionQuery {
  keyword?: string
  subjectId?: string
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface InterviewQuestionSavePayload {
  subjectId: string
  content: string
  images?: string[]
  referencePoints: string
  scoringPoints: string
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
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

/** A41 面试题上架 / 下架 */
export function updateInterviewQuestionStatus(
  questionId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/interview-questions/${questionId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A42 删除面试题 */
export function deleteInterviewQuestion(questionId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/interview-questions/${questionId}`, method: 'delete' })
}
