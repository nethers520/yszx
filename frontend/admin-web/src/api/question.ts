import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { BatchDeleteResult } from '@/types/api'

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
  createdAt: string
  updatedAt: string
}

export interface QuestionQuery {
  keyword?: string
  subjectId?: string
  stageId?: string
  type?: QuestionType | ''
  level?: DifficultyLevel | ''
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

/** 题目批量导入失败明细 */
export interface QuestionImportFailure {
  rowNumber: number
  stem: string
  reason: string
}

/** A69 题目批量导入结果 */
export interface QuestionImportResult {
  totalCount: number
  successCount: number
  failCount: number
  failures: QuestionImportFailure[]
}

/** A36 删除题目 */
export function deleteQuestion(questionId: string): Promise<{ deleted: boolean }> {
  return request<{ deleted: boolean }>({ url: `/admin/questions/${questionId}`, method: 'delete' })
}

/** A69 批量导入题目（Excel 文件） */
export function importQuestions(file: File): Promise<QuestionImportResult> {
  const formData = new FormData()
  formData.append('file', file)
  return request<QuestionImportResult>({
    url: '/admin/questions/import',
    method: 'post',
    data: formData,
    timeout: 120000,
  })
}

/** A72 批量删除题目 */
export function batchDeleteQuestions(ids: string[]): Promise<BatchDeleteResult> {
  return request<BatchDeleteResult>({ url: '/admin/questions/batch', method: 'delete', data: { ids } })
}
