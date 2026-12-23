<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { nextSortOrder } from '@/utils/sortOrder'
import { CONTENT_STATUS_OPTIONS } from '@/utils/dict'
import {
  createSubject,
  deleteSubject,
  fetchSubjectStats,
  fetchSubjects,
  updateSubject,
  updateSubjectStatus,
  type ContentStatus,
  type SubjectItem,
  type SubjectStats,
} from '@/api/subject'

const router = useRouter()

// ---------------- 全局统计（不随筛选条件变化） ----------------
const stats = ref<SubjectStats | null>(null)
const statsLoading = ref(false)

async function loadStats(): Promise<void> {
  statsLoading.value = true
  try {
    stats.value = await fetchSubjectStats()
  } catch {
    stats.value = null
  } finally {
    statsLoading.value = false
  }
}

// ---------------- 列表 ----------------
const keyword = ref('')
const statusFilter = ref<ContentStatus | ''>('')
const list = ref<SubjectItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

async function loadSubjects(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchSubjects({
      keyword: keyword.value.trim() || undefined,
      status: statusFilter.value || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadSubjects()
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
  void loadSubjects()
}

function handleReset(): void {
  keyword.value = ''
  statusFilter.value = ''
  resetPage()
  void loadSubjects()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadSubjects()
}

function goStages(subject: SubjectItem): void {
  void router.push(`/content/subjects/${subject.id}/stages`)
}

onMounted(() => {
  void loadStats()
  void loadSubjects()
})

// ---------------- 新增 / 编辑弹窗 ----------------
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingSubject = ref<SubjectItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  name: '',
  icon: '',
  interviewDrawCount: 5,
  sortOrder: 1,
  status: 'off' as ContentStatus,
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入学科名称', trigger: 'blur' },
    { max: 50, message: '学科名称长度不能超过 50 个字符', trigger: 'blur' },
  ],
  icon: [{ max: 16, message: '图标长度不能超过 16 个字符', trigger: 'blur' }],
  interviewDrawCount: [{ required: true, message: '请输入面试抽题数', trigger: 'change' }],
  sortOrder: [{ required: true, message: '请输入排序号', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetForm(): void {
  form.name = ''
  form.icon = ''
  form.interviewDrawCount = 5
  form.sortOrder = 1
  form.status = 'off'
}

async function loadDefaultSortOrder(): Promise<void> {
  try {
    const sortOrders: number[] = []
    let page = 1
    const pageSize = 50
    while (true) {
      const result = await fetchSubjects({ page, size: pageSize })
      sortOrders.push(...result.list.map((item) => item.sortOrder))
      if (sortOrders.length >= result.total || result.list.length === 0) {
        break
      }
      page += 1
    }
    if (dialogVisible.value && dialogMode.value === 'create') {
      form.sortOrder = nextSortOrder(sortOrders)
    }
  } catch {
    // 获取已有排序号失败时保留默认值 1
  }
}

function openCreateDialog(): void {
  dialogMode.value = 'create'
  editingSubject.value = null
  resetForm()
  dialogVisible.value = true
  formRef.value?.clearValidate()
  void loadDefaultSortOrder()
}

function openEditDialog(subject: SubjectItem): void {
  dialogMode.value = 'edit'
  editingSubject.value = subject
  form.name = subject.name
  form.icon = subject.icon ?? ''
  form.interviewDrawCount = subject.interviewDrawCount
  form.sortOrder = subject.sortOrder
  form.status = subject.status
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submitForm(): Promise<void> {
  if (submitting.value) {
    return
  }
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      icon: form.icon.trim() || null,
      interviewDrawCount: form.interviewDrawCount,
      sortOrder: form.sortOrder,
      status: form.status,
    }
    if (dialogMode.value === 'create') {
      await createSubject(payload)
      ElMessage.success('学科已创建')
    } else if (editingSubject.value) {
      await updateSubject(editingSubject.value.id, payload)
      ElMessage.success('学科已保存')
    }
    dialogVisible.value = false
    await Promise.all([loadSubjects(), loadStats()])
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

// ---------------- 上下架 / 删除 ----------------
async function handleToggleStatus(subject: SubjectItem): Promise<void> {
  const nextStatus: ContentStatus = subject.status === 'on' ? 'off' : 'on'
  if (nextStatus === 'off') {
    try {
      await ElMessageBox.confirm(
        `下架后「${subject.name}」及其下阶段、路线、课程、题目、面试题在学员端均不可见（历史记录不受影响），确定下架吗？`,
        '下架学科',
        { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateSubjectStatus(subject.id, nextStatus)
    ElMessage.success(nextStatus === 'on' ? `已上架学科「${subject.name}」` : `已下架学科「${subject.name}」`)
    await loadSubjects()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

async function handleDelete(subject: SubjectItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除学科「${subject.name}」吗？删除后不可恢复；若其下存在阶段、路线、课程、面试题或学员记录将无法删除，请改为下架。`,
      '删除学科',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteSubject(subject.id)
    ElMessage.success('学科已删除')
    await Promise.all([loadSubjects(), loadStats()])
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>学科管理</h1>
        <div class="sub">维护平台学科；学科下架后其下阶段、路线、课程、题目与面试题在学员端均不可见</div>
      </div>
      <el-button v-perm="'subject:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增学科</el-button>
    </div>

    <!-- 全局统计卡片（不区分上下架，不随筛选条件变化） -->
    <div v-loading="statsLoading" class="stats-grid">
      <div class="stat-card stat-subject">
        <span class="stat-icon">📚</span>
        <div class="stat-info">
          <div class="stat-label">学科总数</div>
          <div class="stat-value">{{ stats ? stats.subjectTotal : '—' }}</div>
        </div>
      </div>
      <div class="stat-card stat-with-stage">
        <span class="stat-icon">🗂️</span>
        <div class="stat-info">
          <div class="stat-label">有阶段的学科</div>
          <div class="stat-value">{{ stats ? stats.subjectWithStageCount : '—' }}</div>
        </div>
      </div>
      <div class="stat-card stat-stage">
        <span class="stat-icon">🧩</span>
        <div class="stat-info">
          <div class="stat-label">阶段总数</div>
          <div class="stat-value">{{ stats ? stats.stageTotal : '—' }}</div>
        </div>
      </div>
      <div class="stat-card stat-question">
        <span class="stat-icon">✏️</span>
        <div class="stat-info">
          <div class="stat-label">题目总数</div>
          <div class="stat-value">{{ stats ? stats.questionTotal : '—' }}</div>
        </div>
      </div>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索学科名称"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 140px" @change="handleSearch">
          <el-option v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column prop="sortOrder" label="排序号" width="80" align="center" />
        <el-table-column label="学科名称" min-width="150">
          <template #default="{ row }">
            <span class="name-cell">
              <span v-if="row.icon" class="name-icon">{{ row.icon }}</span>
              <strong class="name-text">{{ row.name }}</strong>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="面试抽题数" width="110" align="center">
          <template #default="{ row }">{{ row.interviewDrawCount }} 题</template>
        </el-table-column>
        <el-table-column prop="stageCount" label="阶段数" width="90" align="center" />
        <el-table-column prop="routeCount" label="路线数" width="90" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'on' ? 'success' : 'info'" effect="light" size="small">
              {{ row.status === 'on' ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="165">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.updatedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'stage:view'" link type="primary" size="small" @click="goStages(row)">
                阶段管理
              </el-button>
              <el-button v-perm="'subject:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'subject:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'on' ? '下架' : '上架' }}
              </el-button>
              <el-button v-perm="'subject:delete'" link type="danger" size="small" @click="handleDelete(row)">
                删除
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

    <!-- 新增 / 编辑学科 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增学科' : '编辑学科'"
      width="560px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <el-form-item label="学科名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入学科名称，全局唯一" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="图标（Emoji）" prop="icon">
          <div class="icon-input-row">
            <el-input
              v-model="form.icon"
              placeholder="选填，直接输入一个 Emoji，如 📘"
              maxlength="16"
              show-word-limit
            />
            <span class="icon-preview" :class="{ empty: !form.icon.trim() }" title="图标预览">
              {{ form.icon.trim() || '—' }}
            </span>
          </div>
          <div class="form-hint">选填，直接输入 Emoji 即可；未填写时列表不展示图标</div>
        </el-form-item>
        <el-form-item label="面试抽题数 N" prop="interviewDrawCount">
          <el-input-number v-model="form.interviewDrawCount" :min="1" :max="20" :step="1" style="width: 200px" />
          <div class="form-hint">AI 面试时从该学科上架面试题中随机抽取的题目数量，范围 1～20，默认 5</div>
        </el-form-item>
        <el-form-item label="排序号" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="1" :max="999" :step="1" style="width: 200px" />
          <div class="form-hint">数值越小越靠前，范围 1～999</div>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
          <div class="form-hint">新建默认下架；上架后学员端可见</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  min-width: 0;
  transition: box-shadow 0.2s, transform 0.2s;
}

.stat-card:hover {
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
}

.stat-icon {
  flex: none;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  line-height: 1;
}

.stat-subject .stat-icon {
  background: #eef2ff;
}

.stat-with-stage .stat-icon {
  background: #ecfdf5;
}

.stat-stage .stat-icon {
  background: #fffbeb;
}

.stat-question .stat-icon {
  background: #fdf2f8;
}

.stat-info {
  min-width: 0;
}

.stat-label {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.4;
}

.stat-value {
  margin-top: 2px;
  color: var(--ink);
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

.name-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.name-icon {
  font-size: 18px;
  line-height: 1;
  flex: none;
}

.name-text {
  font-weight: 600;
  color: var(--ink);
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.icon-input-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.icon-input-row :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.icon-preview {
  flex: none;
  width: 44px;
  height: 40px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #f8fafc;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  line-height: 1;
}

.icon-preview.empty {
  color: var(--line-2);
  font-size: 14px;
}
</style>
