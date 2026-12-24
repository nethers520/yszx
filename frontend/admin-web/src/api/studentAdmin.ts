import { request } from '@/utils/request'
import type { PageResult } from '@/types/api'

/** 学员账号状态 */
export type StudentAccountStatus = 'enabled' | 'disabled'

/** 学员列表项（对齐接口 StudentAdminItem） */
export interface StudentItem {
  id: string
  phone: string
  nickname: string
  avatarUrl: string | null
  status: StudentAccountStatus
  createdAt: string
  lastLoginAt: string | null
}

/** 学员筛选条件（列表、导出共用） */
export interface StudentFilterParams {
  keyword?: string
  status?: StudentAccountStatus | ''
  /** 注册日期起（YYYY-MM-DD） */
  registeredFrom?: string
  /** 注册日期止（YYYY-MM-DD） */
  registeredTo?: string
}

export interface StudentQuery extends StudentFilterParams {
  page: number
  size: number
}

/** 课程所属学科简要信息 */
export interface StudentSubjectRef {
  id: string
  name: string
}

/** 路线进度项 */
export interface RouteProgressItem {
  routeId: string
  routeName: string
  completedCourseCount: number
  totalCourseCount: number
  percent: number
}

/** 课程完成记录项 */
export interface StudentCompletionItem {
  courseId: string
  courseName: string
  subjects: StudentSubjectRef[]
  completedAt: string
}

/** 已完成的练习记录项 */
export interface FinishedPracticeItem {
  practiceId: string
  mode: 'normal' | 'wrong'
  stageId: string | null
  stageName: string | null
  finishedAt: string
  totalCount: number
  correctCount: number
  correctRate: number
}

/** 面试记录列表项 */
export interface StudentInterviewItem {
  interviewId: string
  subjectId: string
  subjectName: string
  status: 'ongoing' | 'scoring' | 'done' | 'failed' | 'expired'
  startedAt: string
  submittedAt: string | null
  finishedAt: string | null
  totalScore: number | null
  grade: string | null
}

/** A44 学员详情（聚合） */
export interface StudentDetail {
  basic: StudentItem
  learning: {
    completedCourseCount: number
    routeProgress: RouteProgressItem[]
    completions: StudentCompletionItem[]
  }
  practice: {
    totalAnswers: number
    correctAnswers: number
    correctRate: number | null
    wrongQuestionCount: number
    finishedPractices: FinishedPracticeItem[]
  }
  interviews: StudentInterviewItem[]
}

/** A45 面试报告逐题明细 */
export interface InterviewReportQuestion {
  seq: number
  interviewQuestionId: string
  content: string
  images: string[]
  answerText: string | null
  score: number | null
  comment: string | null
  referencePoints: string | null
}

/** A45 面试报告（InterviewReport） */
export interface InterviewReport {
  interviewId: string
  subjectId: string
  subjectName: string
  status: 'ongoing' | 'scoring' | 'done' | 'failed' | 'expired'
  startedAt: string
  expireAt: string
  submittedAt: string | null
  finishedAt: string | null
  totalScore: number | null
  grade: string | null
  summary: string | null
  failReason: string | null
  questions: InterviewReportQuestion[]
}

/** A43 学员列表 */
export function fetchStudents(params: StudentQuery): Promise<PageResult<StudentItem>> {
  return request<PageResult<StudentItem>>({ url: '/admin/students', method: 'get', params })
}

/** A44 学员详情（聚合） */
export function fetchStudentDetail(studentId: string): Promise<StudentDetail> {
  return request<StudentDetail>({ url: `/admin/students/${studentId}`, method: 'get' })
}

/** A45 查看学员面试报告 */
export function fetchStudentInterviewReport(studentId: string, interviewId: string): Promise<InterviewReport> {
  return request<InterviewReport>({
    url: `/admin/students/${studentId}/interviews/${interviewId}/report`,
    method: 'get',
  })
}

/** A46 启用 / 禁用学员 */
export function updateStudentStatus(
  studentId: string,
  status: StudentAccountStatus,
): Promise<{ id: string; status: StudentAccountStatus }> {
  return request<{ id: string; status: StudentAccountStatus }>({
    url: `/admin/students/${studentId}/status`,
    method: 'patch',
    data: { status },
  })
}

/** A47 重置学员密码 */
export function resetStudentPassword(studentId: string, newPassword: string): Promise<{ reset: boolean }> {
  return request<{ reset: boolean }>({
    url: `/admin/students/${studentId}/password`,
    method: 'put',
    data: { newPassword },
  })
}

/** A48 导出学员列表（CSV 文件流） */
export function exportStudents(params: StudentFilterParams): Promise<Blob> {
  return request<Blob>({
    url: '/admin/students/export',
    method: 'get',
    params,
    responseType: 'blob',
    timeout: 60000,
  })
}
