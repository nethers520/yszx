import { computed, reactive } from 'vue'

/** 列表分页状态封装：与统一分页结构 PageResult 对应（page 从 1 开始） */
export function usePagination(initialSize = 10) {
  const pagination = reactive({
    page: 1,
    size: initialSize,
    total: 0,
  })

  const totalPages = computed(() => (pagination.total === 0 ? 0 : Math.ceil(pagination.total / pagination.size)))

  function setTotal(total: number): void {
    pagination.total = total
  }

  function resetPage(): void {
    pagination.page = 1
  }

  return { pagination, totalPages, setTotal, resetPage }
}
