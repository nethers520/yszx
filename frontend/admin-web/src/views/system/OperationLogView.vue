<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Download, Search } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import {
  OPERATION_ACTION_OPTIONS,
  OPERATION_MODULE_OPTIONS,
  formatOperationAction,
  formatOperationModule,
} from '@/utils/dict'
import {
  deleteAllOperationLogs,
  deleteOperationLogs,
  exportOperationLogs,
  fetchOperationLogs,
  type OperationLogFilterParams,
  type OperationLogItem,
} from '@/api/operationLog'

const authStore = useAuthStore()

// ---------------- 列表与筛选 ----------------
const operator = ref('')
const moduleFilter = ref('')
const actionFilter = ref('')
const dateRange = ref<[string, string] | null>(null)

const list = ref<OperationLogItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

// 仅内置超级管理员可导出 / 删除（服务端同样校验，无法分配给其他角色）
const multipleSelection = ref<OperationLogItem[]>([])
const exporting = ref(false)
const deleting = ref(false)

function buildFilterParams(): OperationLogFilterParams {
  return {
    operator: operator.value.trim() || undefined,
    module: moduleFilter.value || undefined,
    action: actionFilter.value || undefined,
    from: dateRange.value?.[0] || undefined,
    to: dateRange.value?.[1] || undefined,
  }
}

function clearFilters(): void {
  operator.value = ''
  moduleFilter.value = ''
  actionFilter.value = ''
  dateRange.value = null
}

async function loadLogs(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchOperationLogs({
      ...buildFilterParams(),
      page: pagination.page,
      size: pagination.size,
    })
    // 删除后当前页为空时自动回退一页
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadLogs()
      return
    }
    list.value = result.list
    setTotal(result.total)
  } catch {
    list.value = []
    setTotal(0)
  } finally {
    loading.value = false
  }
}

function handleSearch(): void {
  resetPage()
  void loadLogs()
}

function handleReset(): void {
  clearFilters()
  resetPage()
  void loadLogs()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadLogs()
}

function handleSelectionChange(rows: OperationLogItem[]): void {
  multipleSelection.value = rows
}

onMounted(() => {
  void loadLogs()
})

// ---------------- 导出（仅内置超级管理员） ----------------
function fileTimestamp(date: Date): string {
  const pad = (value: number): string => (value < 10 ? `0${value}` : String(value))
  return `${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}-${pad(date.getHours())}${pad(date.getMinutes())}${pad(date.getSeconds())}`
}

async function handleExport(): Promise<void> {
  if (exporting.value) {
    return
  }
  exporting.value = true
  try {
    const blob = await exportOperationLogs(buildFilterParams())
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `operation-logs-${fileTimestamp(new Date())}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    ElMessage.success('操作日志导出成功')
    // 导出行为会生成一条操作日志，刷新列表
    await loadLogs()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    exporting.value = false
  }
}

// ---------------- 批量删除（仅内置超级管理员） ----------------
async function handleBatchDelete(): Promise<void> {
  const rows = multipleSelection.value
  if (rows.length === 0 || deleting.value) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定删除选中的 ${rows.length} 条操作日志吗？删除后不可恢复。`,
      '批量删除操作日志',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    const result = await deleteOperationLogs(rows.map((row) => row.id))
    multipleSelection.value = []
    ElMessage.success(`已删除 ${result.deleted} 条操作日志`)
    await loadLogs()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    deleting.value = false
  }
}

// ---------------- 一键删除全部（仅内置超级管理员，强确认） ----------------
async function handleClearAll(): Promise<void> {
  if (deleting.value) {
    return
  }
  try {
    await ElMessageBox.prompt(
      '此操作将删除全部操作日志，删除后不可恢复（清空后会保留一条清空记录）。请输入「清空」以确认：',
      '一键删除操作日志',
      {
        confirmButtonText: '确认清空',
        cancelButtonText: '取消',
        type: 'warning',
        inputPlaceholder: '请输入：清空',
        inputValidator: (value: string) => value === '清空' || '请输入「清空」以确认',
        confirmButtonClass: 'el-button--danger',
      },
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    const result = await deleteAllOperationLogs()
    multipleSelection.value = []
    clearFilters()
    resetPage()
    ElMessage.success(`已删除全部操作日志（共 ${result.deleted} 条），并保留一条清空记录`)
    await loadLogs()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>操作日志</h1>
        <div class="sub">
          记录后台登录（成功 / 失败）与全部写操作；导出与删除仅内置超级管理员可用
        </div>
      </div>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="operator"
          placeholder="操作人账号 / 姓名"
          clearable
          style="width: 200px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="moduleFilter" placeholder="全部模块" clearable style="width: 150px" @change="handleSearch">
          <el-option
            v-for="item in OPERATION_MODULE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-select
          v-model="actionFilter"
          placeholder="全部操作类型"
          clearable
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option
            v-for="item in OPERATION_ACTION_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          unlink-panels
          style="width: 260px"
          @change="handleSearch"
        />
        <el-button :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>

        <div v-if="authStore.isBuiltinAdmin" class="toolbar-actions">
          <el-button :icon="Download" :loading="exporting" :disabled="deleting" @click="handleExport">
            导出
          </el-button>
          <el-button
            type="danger"
            plain
            :icon="Delete"
            :disabled="deleting || multipleSelection.length === 0"
            @click="handleBatchDelete"
          >
            批量删除{{ multipleSelection.length > 0 ? `（${multipleSelection.length}）` : '' }}
          </el-button>
          <el-button type="danger" :icon="Delete" :loading="deleting" @click="handleClearAll">一键删除</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="list"
        row-key="id"
        empty-text="暂无符合条件的日志"
        @selection-change="handleSelectionChange"
      >
        <el-table-column v-if="authStore.isBuiltinAdmin" type="selection" width="44" />
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">
            <span class="time-text">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作人" min-width="140">
          <template #default="{ row }">
            <div class="operator-name">{{ row.operatorName || '—' }}</div>
            <div class="cell-sub">{{ row.operatorAccount || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="模块" width="140">
          <template #default="{ row }">
            {{ formatOperationModule(row.module) }}
          </template>
        </el-table-column>
        <el-table-column label="操作类型" width="120">
          <template #default="{ row }">
            {{ formatOperationAction(row.action) }}
          </template>
        </el-table-column>
        <el-table-column label="操作对象" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.target || '—' }}
          </template>
        </el-table-column>
        <el-table-column label="结果" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result === 'success' ? 'success' : 'danger'" effect="light" size="small">
              {{ row.result === 'success' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="IP" width="150">
          <template #default="{ row }">
            <span class="ip-text">{{ row.ip || '—' }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <span class="table-total">共 {{ pagination.total }} 条</span>
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="pagination.page"
          :page-size="pagination.size"
          :total="pagination.total"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-left: auto;
}

.time-text {
  white-space: nowrap;
  color: var(--ink-2);
  font-size: 13px;
}

.operator-name {
  font-weight: 600;
  color: var(--ink);
  line-height: 1.4;
}

.ip-text {
  color: var(--muted);
  font-size: 13px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
}

@media (max-width: 860px) {
  .toolbar-actions {
    margin-left: 0;
  }
}
</style>
