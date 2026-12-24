<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Download, Search } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { ACCOUNT_STATUS_OPTIONS } from '@/utils/dict'
import {
  exportStudents,
  fetchStudents,
  resetStudentPassword,
  updateStudentStatus,
  type StudentAccountStatus,
  type StudentFilterParams,
  type StudentItem,
} from '@/api/studentAdmin'

const router = useRouter()

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const statusFilter = ref<StudentAccountStatus | ''>('')
const dateRange = ref<[string, string] | null>(null)
const list = ref<StudentItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

function buildFilterParams(): StudentFilterParams {
  return {
    keyword: keyword.value.trim() || undefined,
    status: statusFilter.value || undefined,
    registeredFrom: dateRange.value?.[0] || undefined,
    registeredTo: dateRange.value?.[1] || undefined,
  }
}

async function loadStudents(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchStudents({
      ...buildFilterParams(),
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadStudents()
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
  void loadStudents()
}

function handleReset(): void {
  keyword.value = ''
  statusFilter.value = ''
  dateRange.value = null
  resetPage()
  void loadStudents()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadStudents()
}

onMounted(() => {
  void loadStudents()
})

function goDetail(student: StudentItem): void {
  void router.push(`/students/${student.id}`)
}

function avatarText(nickname: string): string {
  return (nickname || '学').trim().slice(0, 1)
}

// ---------------- 启用 / 禁用 ----------------
async function handleToggleStatus(student: StudentItem): Promise<void> {
  const nextStatus: StudentAccountStatus = student.status === 'enabled' ? 'disabled' : 'enabled'
  if (nextStatus === 'disabled') {
    try {
      await ElMessageBox.confirm(
        `禁用后学员「${student.nickname}」将无法登录，且现有登录会话立即失效，确定禁用吗？`,
        '禁用学员',
        { confirmButtonText: '禁用', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateStudentStatus(student.id, nextStatus)
    ElMessage.success(nextStatus === 'enabled' ? '已启用该学员账号' : '已禁用该学员账号')
    await loadStudents()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 重置密码 ----------------
const resetDialogVisible = ref(false)
const resetTarget = ref<StudentItem | null>(null)
const resetFormRef = ref<FormInstance>()
const resetSubmitting = ref(false)
const resetForm = reactive({ newPassword: '' })

const resetRules: FormRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/,
      message: '新密码需为 6～20 位，且至少包含字母和数字',
      trigger: 'blur',
    },
  ],
}

function openResetPassword(student: StudentItem): void {
  resetTarget.value = student
  resetForm.newPassword = ''
  resetDialogVisible.value = true
  resetFormRef.value?.clearValidate()
}

async function submitResetPassword(): Promise<void> {
  if (resetSubmitting.value || !resetTarget.value) {
    return
  }
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  resetSubmitting.value = true
  try {
    await resetStudentPassword(resetTarget.value.id, resetForm.newPassword)
    ElMessage.success(`已重置学员「${resetTarget.value.nickname}」的密码，其全部登录会话已失效`)
    resetDialogVisible.value = false
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    resetSubmitting.value = false
  }
}

// ---------------- 导出 ----------------
const exporting = ref(false)

function fileTimestamp(date: Date): string {
  const pad = (value: number): string => (value < 10 ? `0${value}` : String(value))
  return `${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}${pad(date.getHours())}${pad(date.getMinutes())}${pad(date.getSeconds())}`
}

async function handleExport(): Promise<void> {
  if (exporting.value) {
    return
  }
  exporting.value = true
  try {
    const blob = await exportStudents(buildFilterParams())
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `students_${fileTimestamp(new Date())}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    ElMessage.success('学员列表导出成功')
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>学员管理</h1>
        <div class="sub">学员端账号体系与后台相互隔离；支持检索筛选、查看详情、启用禁用、重置密码与导出</div>
      </div>
      <el-button v-perm="'student:export'" :icon="Download" :loading="exporting" @click="handleExport">
        导出学员
      </el-button>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索手机号 / 昵称"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="handleSearch">
          <el-option v-for="item in ACCOUNT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="注册开始日期"
          end-placeholder="注册结束日期"
          style="width: 260px"
          @change="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column label="手机号" min-width="140">
          <template #default="{ row }">
            <strong class="phone-text">{{ row.phone }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="昵称" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <img v-if="row.avatarUrl" :src="row.avatarUrl" alt="学员头像" class="user-avatar" referrerpolicy="no-referrer" />
              <span v-else class="user-avatar user-avatar-default">{{ avatarText(row.nickname) }}</span>
              <span class="nickname-text">{{ row.nickname }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'enabled' ? 'success' : 'danger'" effect="light" size="small">
              {{ row.status === 'enabled' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="165">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最近登录时间" width="165">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.lastLoginAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'student:detail'" link type="primary" size="small" @click="goDetail(row)">
                查看详情
              </el-button>
              <el-button v-perm="'student:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'enabled' ? '禁用' : '启用' }}
              </el-button>
              <el-button v-perm="'student:reset'" link type="primary" size="small" @click="openResetPassword(row)">
                重置密码
              </el-button>
            </div>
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

    <!-- 重置密码 -->
    <el-dialog
      v-model="resetDialogVisible"
      title="重置学员密码"
      width="480px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-alert
        :title="`即将重置学员「${resetTarget?.nickname ?? ''}」（${resetTarget?.phone ?? ''}）的登录密码，重置后其全部登录会话将立即失效。`"
        type="warning"
        :closable="false"
        show-icon
        class="reset-tip"
      />
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-position="top" hide-required-asterisk>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="resetForm.newPassword"
            type="password"
            show-password
            placeholder="请输入新密码，6～20 位，至少包含字母和数字"
            maxlength="20"
            @keyup.enter="submitResetPassword"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetSubmitting" @click="submitResetPassword">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.phone-text {
  font-weight: 600;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  flex: none;
  background: #eef2ff;
}

.user-avatar-default {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--primary);
  font-size: 12px;
  font-weight: 700;
}

.nickname-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.reset-tip {
  margin-bottom: 14px;
}
</style>
