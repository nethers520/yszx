/** 时间格式化工具：接口返回 UTC ISO-8601，展示层转换为本地时间 */

function pad(value: number): string {
  return value < 10 ? `0${value}` : String(value)
}

/** 格式化为 YYYY-MM-DD HH:mm（本地时区）；空值返回 fallback */
export function formatDateTime(value?: string | null, fallback = '—'): string {
  if (!value) {
    return fallback
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return fallback
  }
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

/** 格式化为 YYYY-MM-DD（本地时区）；空值返回 fallback */
export function formatDate(value?: string | null, fallback = '—'): string {
  if (!value) {
    return fallback
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return fallback
  }
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/** 正确率等百分比展示：null 显示为 "—" */
export function formatPercent(value?: number | null): string {
  return value === null || value === undefined ? '—' : `${value}%`
}
