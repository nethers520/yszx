<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { ArrowLeft, Plus, Refresh, Search } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { nextSortOrder } from '@/utils/sortOrder'
import { CONTENT_STATUS_OPTIONS } from '@/utils/dict'
import { fetchSubjectDetail } from '@/api/subject'
import {
  createStage,
  deleteStage,
  fetchStages,
  updateStage,
  updateStageStatus,
  type StageItem,
} from '@/api/stage'
import type { ContentStatus } from '@/api/subject'

const route = useRoute()
const router = useRouter()
const subjectId = computed(() => String(route.params.subjectId ?? ''))
const subjectName = ref('')

// ---------------- 列表 ----------------
const keyword = ref('')
const statusFilter = ref<ContentStatus | ''>('')
const list = ref<StageItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

async function loadSubjectName(): Promise<void> {
  try {
    const subject = await fetchSubjectDetail(subjectId.value, true)
    subjectName.value = subject.name
  } catch {
    // 无学科查看权限时仅不展示学科名称，不影响阶段列表
    subjectName.value = ''
  }
}

async function loadStages(): Promise<void> {
  if (!subjectId.value) {
    return
  }
  loading.value = true
  try {
    const result = await fetchStages(subjectId.value, {
      keyword: keyword.value.trim() || undefined,
      status: statusFilter.value || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadStages()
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
  void loadStages()
}

function handleReset(): void {
  keyword.value = ''
  statusFilter.value = ''
  resetPage()
  void loadStages()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadStages()
}

function goBack(): void {
  void router.push('/content/subjects')
}

onMounted(() => {
  void loadSubjectName()
  void loadStages()
})

// ---------------- 新增 / 编辑弹窗 ----------------
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingStage = ref<StageItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  name: '',
  sortOrder: 1,
  status: 'off' as ContentStatus,
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入阶段名称', trigger: 'blur' },
    { max: 50, message: '阶段名称长度不能超过 50 个字符', trigger: 'blur' },
  ],
  sortOrder: [{ required: true, message: '请输入排序号', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetForm(): void {
  form.name = ''
  form.sortOrder = 1
  form.status = 'off'
}

async function loadDefaultSortOrder(): Promise<void> {
  if (!subjectId.value) {
    return
  }
  try {
    const sortOrders: number[] = []
    let page = 1
    const pageSize = 50
    while (true) {
      const result = await fetchStages(subjectId.value, { page, size: pageSize })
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
  editingStage.value = null
  resetForm()
  dialogVisible.value = true
  formRef.value?.clearValidate()
  void loadDefaultSortOrder()
}

function openEditDialog(stage: StageItem): void {
  dialogMode.value = 'edit'
  editingStage.value = stage
  form.name = stage.name
  form.sortOrder = stage.sortOrder
  form.status = stage.status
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
      sortOrder: form.sortOrder,
      status: form.status,
    }
    if (dialogMode.value === 'create') {
      await createStage(subjectId.value, payload)
      ElMessage.success('阶段已创建')
    } else if (editingStage.value) {
      await updateStage(editingStage.value.id, payload)
      ElMessage.success('阶段已保存')
    }
    dialogVisible.value = false
    await loadStages()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

// ---------------- 上下架 / 删除 ----------------
async function handleToggleStatus(stage: StageItem): Promise<void> {
  const nextStatus: ContentStatus = stage.status === 'on' ? 'off' : 'on'
  if (nextStatus === 'off') {
    try {
      await ElMessageBox.confirm(
        `下架后阶段「${stage.name}」及其下题目在学员端均不再展示、不可练习（历史记录不受影响），确定下架吗？`,
        '下架阶段',
        { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateStageStatus(stage.id, nextStatus)
    ElMessage.success(nextStatus === 'on' ? `已上架阶段「${stage.name}」` : `已下架阶段「${stage.name}」`)
    await loadStages()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

async function handleDelete(stage: StageItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除阶段「${stage.name}」吗？删除后不可恢复；若其下存在题目或练习记录将无法删除，请改为下架。`,
      '删除阶段',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteStage(stage.id)
    ElMessage.success('阶段已删除')
    await loadStages()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div class="title-area">
        <el-button :icon="ArrowLeft" @click="goBack">返回学科列表</el-button>
        <div>
          <h1>阶段管理{{ subjectName ? ` · ${subjectName}` : '' }}</h1>
          <div class="sub">阶段归属于学科，作为刷题题目的挂载点；同一学科内阶段名称唯一</div>
        </div>
      </div>
      <el-button v-perm="'stage:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增阶段</el-button>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索阶段名称"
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
        <el-table-column label="阶段名称" min-width="150">
          <template #default="{ row }">
            <strong class="name-text">{{ row.name }}</strong>
          </template>
        </el-table-column>
        <el-table-column prop="questionCount" label="题目数" width="85" align="center" />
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
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'stage:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'stage:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'on' ? '下架' : '上架' }}
              </el-button>
              <el-button v-perm="'stage:delete'" link type="danger" size="small" @click="handleDelete(row)">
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

    <!-- 新增 / 编辑阶段 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增阶段' : '编辑阶段'"
      width="560px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <el-form-item label="阶段名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入阶段名称，同一学科内唯一" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="排序号" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="1" :max="999" :step="1" style="width: 200px" />
          <div class="form-hint">学科内阶段展示顺序，数值越小越靠前，范围 1～999</div>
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
.title-area {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.name-text {
  font-weight: 600;
  color: var(--ink);
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

</style>
