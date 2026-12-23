/** 排序号上限（与后端校验一致） */
export const MAX_SORT_ORDER = 999

/** 根据已有排序号计算新建时的默认排序号：最大值 + 1，无数据时为 1，不超过上限 */
export function nextSortOrder(sortOrders: number[]): number {
  const max = sortOrders.reduce((current, value) => {
    const num = Number(value)
    return Number.isFinite(num) && num > current ? num : current
  }, 0)
  return Math.min(Math.max(max + 1, 1), MAX_SORT_ORDER)
}
