/** 后台字典与展示文案映射（接口中的枚举保持数据库编码，展示层统一转中文） */

export const ACCOUNT_STATUS_OPTIONS = [
  { value: 'enabled', label: '启用' },
  { value: 'disabled', label: '禁用' },
] as const

export const ACCOUNT_STATUS_LABEL: Record<string, string> = {
  enabled: '启用',
  disabled: '禁用',
}

/** 内容上下架状态（学科 / 阶段 / 路线 / 课程 / 题目 / 面试题通用） */
export const CONTENT_STATUS_OPTIONS = [
  { value: 'on', label: '上架' },
  { value: 'off', label: '下架' },
] as const

export const CONTENT_STATUS_LABEL: Record<string, string> = {
  on: '上架',
  off: '下架',
}

/** 刷题题型 */
export const QUESTION_TYPE_OPTIONS = [
  { value: 'judge', label: '判断题' },
  { value: 'single', label: '单选题' },
  { value: 'multi', label: '多选题' },
  { value: 'short', label: '简答题' },
] as const

export const QUESTION_TYPE_LABEL: Record<string, string> = {
  judge: '判断题',
  single: '单选题',
  multi: '多选题',
  short: '简答题',
}

/** 题目难度 */
export const DIFFICULTY_OPTIONS = [
  { value: 'basic', label: '基础' },
  { value: 'advanced', label: '进阶' },
] as const

export const DIFFICULTY_LABEL: Record<string, string> = {
  basic: '基础',
  advanced: '进阶',
}

/** 操作日志模块编码 → 中文名（与 docs/design/03.数据库设计.md 5.4 节一致） */
export const OPERATION_MODULE_OPTIONS = [
  { value: 'auth', label: '登录认证' },
  { value: 'subject', label: '学科管理' },
  { value: 'stage', label: '阶段管理' },
  { value: 'route', label: '学习路线管理' },
  { value: 'course', label: 'B 站课程库' },
  { value: 'question', label: '刷题题库' },
  { value: 'interview_q', label: '面试题库' },
  { value: 'student', label: '学员管理' },
  { value: 'user', label: '系统用户管理' },
  { value: 'role', label: '角色管理' },
  { value: 'setting', label: '系统设置' },
  { value: 'log', label: '操作日志' },
] as const

/** 操作日志动作编码 → 中文名 */
export const OPERATION_ACTION_OPTIONS = [
  { value: 'login', label: '登录' },
  { value: 'create', label: '新增' },
  { value: 'update', label: '编辑' },
  { value: 'delete', label: '删除' },
  { value: 'online', label: '上架' },
  { value: 'offline', label: '下架' },
  { value: 'enable', label: '启用' },
  { value: 'disable', label: '禁用' },
  { value: 'reset_password', label: '重置密码' },
  { value: 'export', label: '导出' },
  { value: 'arrange', label: '阶段编排' },
  { value: 'grant_permission', label: '配置权限' },
  { value: 'clear', label: '清空' },
] as const

const OPERATION_MODULE_LABEL: Record<string, string> = Object.fromEntries(
  OPERATION_MODULE_OPTIONS.map((item) => [item.value, item.label]),
)

const OPERATION_ACTION_LABEL: Record<string, string> = Object.fromEntries(
  OPERATION_ACTION_OPTIONS.map((item) => [item.value, item.label]),
)

export function formatOperationModule(code: string): string {
  return OPERATION_MODULE_LABEL[code] ?? code
}

export function formatOperationAction(code: string): string {
  return OPERATION_ACTION_LABEL[code] ?? code
}
