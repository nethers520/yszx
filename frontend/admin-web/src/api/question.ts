import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ContentStatus } from '@/api/subject'

/** 刷题题型 */
export type QuestionType = 'judge' | 'single' | 'multi' | 'short'

/** 题目难度：basic=基础，advanced=进阶 */
export type DifficultyLevel = 'basic' | 'advanced'

/** 刷题题目列表项（对齐接口 QuestionAdminListItem） */
export interface QuestionListItem {
  id: string
  stageId: string
  stageName: string
  subjectId: string
  subjectName: string
  type: QuestionType
  level: DifficultyLevel
  stem: string
  sortOrder: number
  status: ContentStatus
  updatedAt: string
}

/** 题目选项 */
export interface QuestionOptionItem {
  optionKey: string
  content: string
  sortOrder: number
}

/** 题目配图（无图片时为空数组 / 空对象） */
export interface QuestionAssets {
  stem: string[]
  analysis: string[]
  reference: string[]
  points: string[]
  options: Record<string, string[]>
}

/** 刷题题目详情（对齐接口 QuestionAdminDetail） */
export interface QuestionDetail {
  id: string
  stageId: string
  stageName: string
  subjectId: string
  subjectName: string
  type: QuestionType
  level: DifficultyLevel
  stem: string
  analysis: string
  referenceAnswer: string | null
  scoringPoints: string | null
  assets: QuestionAssets
  options: QuestionOptionItem[]
  correctOptionKeys: string[]
  sortOrder: number
  status: ContentStatus
  createdAt: string
  updatedAt: string
}

export interface QuestionQuery {
  keyword?: string
  subjectId?: string
  stageId?: string
  type?: QuestionType | ''
  level?: DifficultyLevel | ''
  status?: ContentStatus | ''
  page: number
  size: number
}

export interface QuestionSavePayload {
  stageId: string
  type: QuestionType
  level?: DifficultyLevel
  stem: string
  analysis: string
  referenceAnswer?: string
  scoringPoints?: string
  options?: Array<{ optionKey: string; content: string }>
  correctOptionKeys?: string[]
  assets?: {
    stem?: string[]
    analysis?: string[]
    reference?: string[]
    points?: string[]
    options?: Record<string, string[]>
  }
  sortOrder: number
  /** 新增可选（默认 off）；编辑必填 */
  status?: ContentStatus
}

/** A31 题目列表 */
export function fetchQuestions(params: QuestionQuery): Promise<PageResult<QuestionListItem>> {
  return request<PageResult<QuestionListItem>>({ url: '/admin/questions', method: 'get', params })
}

/** A33 题目详情 */
export function fetchQuestionDetail(questionId: string): Promise<QuestionDetail> {
  return request<QuestionDetail>({ url: `/admin/questions/${questionId}`, method: 'get' })
}

/** A32 新增题目 */
export function createQuestion(data: QuestionSavePayload): Promise<QuestionDetail> {
  return request<QuestionDetail>({ url: '/admin/questions', method: 'post', data })
}

/** A34 编辑题目 */
export function updateQuestion(questionId: string, data: QuestionSavePayload): Promise<QuestionDetail> {
  return request<QuestionDetail>({ url: `/admin/questions/${questionId}`, method: 'put', data })
}

/** A35 题目上架 / 下架 */
export function updateQuestionStatus(
  questionId: string,
  status: ContentStatus,
): Promise<{ id: string; status: ContentStatus }> {
  return request<{ id: string; status: ContentStatus }>({
    url: `/admin/questions/${questionId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A36 删除题目 */
export function deleteQuestion(questionId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/questions/${questionId}`, method: 'delete' })
}
