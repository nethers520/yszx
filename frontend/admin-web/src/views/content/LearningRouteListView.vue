<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Bottom, Delete, Plus, Refresh, Search, Top } from '@element-plus/icons-vue'
import ImageUploader from '@/components/ImageUploader.vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { nextSortOrder } from '@/utils/sortOrder'
import { CONTENT_STATUS_OPTIONS } from '@/utils/dict'
import { fetchSubjects, type ContentStatus, type SubjectItem } from '@/api/subject'
import { fetchCourses, type CourseItem } from '@/api/course'
import {
  arrangeRouteCourses,
  createRoute,
  deleteRoute,
  fetchRouteDetail,
  fetchRoutes,
  updateRoute,
  updateRouteStatus,
  type RouteItem,
} from '@/api/learningRoute'

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const subjectFilter = ref('')
const statusFilter = ref<ContentStatus | ''>('')
const list = ref<RouteItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

const subjectOptions = ref<SubjectItem[]>([])

async function loadSubjectOptions(): Promise<void> {
  try {
    const result = await fetchSubjects({ page: 1, size: 50 })
    subjectOptions.value = result.list
  } catch {
    subjectOptions.value = []
  }
}

async function loadRoutes(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchRoutes({
      keyword: keyword.value.trim() || undefined,
      subjectId: subjectFilter.value || undefined,
      status: statusFilter.value || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadRoutes()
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
  void loadRoutes()
}

function handleReset(): void {
  keyword.value = ''
  subjectFilter.value = ''
  statusFilter.value = ''
  resetPage()
  void loadRoutes()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadRoutes()
}

onMounted(() => {
  void loadSubjectOptions()
  void loadRoutes()
})

// ---------------- 新增 / 编辑弹窗 ----------------
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingRoute = ref<RouteItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  name: '',
  icon: '',
  subjectId: '',
  coverImageUrl: null as string | null,
  sortOrder: 1,
  status: 'off' as ContentStatus,
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入路线名称', trigger: 'blur' },
    { max: 50, message: '路线名称长度不能超过 50 个字符', trigger: 'blur' },
  ],
  icon: [{ max: 16, message: '图标长度不能超过 16 个字符', trigger: 'blur' }],
  subjectId: [{ required: true, message: '请选择所属学科', trigger: 'change' }],
  sortOrder: [{ required: true, message: '请输入排序号', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

const subjectChanged = computed(
  () => dialogMode.value === 'edit' && !!editingRoute.value && form.subjectId !== editingRoute.value.subjectId,
)

function resetForm(): void {
  form.name = ''
  form.icon = ''
  form.subjectId = ''
  form.coverImageUrl = null
  form.sortOrder = 1
  form.status = 'off'
}

async function loadDefaultSortOrder(): Promise<void> {
  try {
    const sortOrders: number[] = []
    let page = 1
    const pageSize = 50
    while (true) {
      const result = await fetchRoutes({ page, size: pageSize })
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
  editingRoute.value = null
  resetForm()
  form.subjectId = subjectFilter.value || ''
  dialogVisible.value = true
  formRef.value?.clearValidate()
  void loadDefaultSortOrder()
}

function openEditDialog(routeItem: RouteItem): void {
  dialogMode.value = 'edit'
  editingRoute.value = routeItem
  form.name = routeItem.name
  form.icon = routeItem.icon ?? ''
  form.subjectId = routeItem.subjectId
  form.coverImageUrl = routeItem.coverImageUrl
  form.sortOrder = routeItem.sortOrder
  form.status = routeItem.status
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
  if (subjectChanged.value) {
    try {
      await ElMessageBox.confirm(
        '修改所属学科后，该路线已编排的课程将被清空，需要重新编排，确定继续吗？',
        '修改所属学科',
        { confirmButtonText: '继续保存', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      icon: form.icon.trim() || null,
      subjectId: form.subjectId,
      coverImageUrl: form.coverImageUrl || null,
      sortOrder: form.sortOrder,
      status: form.status,
    }
    if (dialogMode.value === 'create') {
      await createRoute(payload)
      ElMessage.success('学习路线已创建')
    } else if (editingRoute.value) {
      await updateRoute(editingRoute.value.id, payload)
      ElMessage.success('学习路线已保存')
    }
    dialogVisible.value = false
    await loadRoutes()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

// ---------------- 上下架 / 删除 ----------------
async function handleToggleStatus(routeItem: RouteItem): Promise<void> {
  const nextStatus: ContentStatus = routeItem.status === 'on' ? 'off' : 'on'
  if (nextStatus === 'off') {
    try {
      await ElMessageBox.confirm(
        `下架后学习路线「${routeItem.name}」在学员端不可见（不影响阶段在其他路线中的展示与学员历史记录），确定下架吗？`,
        '下架学习路线',
        { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateRouteStatus(routeItem.id, nextStatus)
    ElMessage.success(nextStatus === 'on' ? `已上架学习路线「${routeItem.name}」` : `已下架学习路线「${routeItem.name}」`)
    await loadRoutes()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

async function handleDelete(routeItem: RouteItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除学习路线「${routeItem.name}」吗？删除后不可恢复，路线内的阶段编排将一并移除，阶段、课程、题目与学习记录不受影响。`,
      '删除学习路线',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteRoute(routeItem.id)
    ElMessage.success('学习路线已删除')
    await loadRoutes()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 课程编排弹窗 ----------------
const arrangeVisible = ref(false)
const arrangeLoading = ref(false)
const arrangeSaving = ref(false)
const arrangingRoute = ref<RouteItem | null>(null)
const subjectCourses = ref<CourseItem[]>([])
const selectedCourses = ref<Array<{ courseId: string; name: string }>>([])
const addCourseId = ref('')

const availableCourses = computed(() => {
  const selectedIds = new Set(selectedCourses.value.map((item) => item.courseId))
  return subjectCourses.value.filter((item) => !selectedIds.has(item.id))
})

async function loadAllSubjectCourses(subjectId: string): Promise<CourseItem[]> {
  const all: CourseItem[] = []
  let page = 1
  const pageSize = 50
  while (true) {
    const result = await fetchCourses({ subjectId, page, size: pageSize })
    all.push(...result.list)
    if (all.length >= result.total || result.list.length === 0) {
      break
    }
    page += 1
  }
  return all
}

async function openArrangeDialog(routeItem: RouteItem): Promise<void> {
  arrangingRoute.value = routeItem
  selectedCourses.value = []
  subjectCourses.value = []
  addCourseId.value = ''
  arrangeVisible.value = true
  arrangeLoading.value = true
  try {
    const [detail, courses] = await Promise.all([
      fetchRouteDetail(routeItem.id),
      loadAllSubjectCourses(routeItem.subjectId),
    ])
    selectedCourses.value = detail.courses.map((course) => ({ courseId: course.courseId, name: course.name }))
    subjectCourses.value = courses
  } catch {
    arrangeVisible.value = false
  } finally {
    arrangeLoading.value = false
  }
}

function addCourse(): void {
  if (!addCourseId.value) {
    return
  }
  const course = subjectCourses.value.find((item) => item.id === addCourseId.value)
  if (!course) {
    return
  }
  selectedCourses.value.push({ courseId: course.id, name: course.name })
  addCourseId.value = ''
}

function moveCourse(index: number, offset: number): void {
  const target = index + offset
  if (target < 0 || target >= selectedCourses.value.length) {
    return
  }
  const next = [...selectedCourses.value]
  const temp = next[index]
  next[index] = next[target]
  next[target] = temp
  selectedCourses.value = next
}

function removeCourse(index: number): void {
  selectedCourses.value.splice(index, 1)
}

async function saveArrange(): Promise<void> {
  if (!arrangingRoute.value || arrangeSaving.value) {
    return
  }
  arrangeSaving.value = true
  try {
    await arrangeRouteCourses(
      arrangingRoute.value.id,
      selectedCourses.value.map((item) => item.courseId),
    )
    ElMessage.success('课程编排已保存')
    arrangeVisible.value = false
    await loadRoutes()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    arrangeSaving.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>学习路线管理</h1>
        <div class="sub">学习路线按顺序引用同一学科下的课程（不复制课程）；保存编排后立即生效</div>
      </div>
      <el-button v-perm="'route:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增路线</el-button>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索路线名称"
          clearable
          style="width: 200px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="subjectFilter" placeholder="全部学科" clearable filterable style="width: 170px" @change="handleSearch">
          <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="handleSearch">
          <el-option v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column prop="sortOrder" label="排序号" width="80" align="center" />
        <el-table-column label="路线名称" min-width="200">
          <template #default="{ row }">
            <div class="route-cell">
              <div class="cover-thumb">
                <img v-if="row.coverImageUrl" :src="row.coverImageUrl" alt="路线封面" />
                <span v-else>无封面</span>
              </div>
              <div>
                <div class="name-line">
                  <span v-if="row.icon" class="row-icon">{{ row.icon }}</span>
                  <strong class="name-text">{{ row.name }}</strong>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="subjectName" label="所属学科" min-width="120" show-overflow-tooltip />
        <el-table-column prop="courseCount" label="课程数" width="85" align="center" />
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
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'route:arrange'" link type="primary" size="small" @click="openArrangeDialog(row)">
                课程编排
              </el-button>
              <el-button v-perm="'route:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'route:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'on' ? '下架' : '上架' }}
              </el-button>
              <el-button v-perm="'route:delete'" link type="danger" size="small" @click="handleDelete(row)">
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

    <!-- 新增 / 编辑路线 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增学习路线' : '编辑学习路线'"
      width="600px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <el-form-item label="路线名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入路线名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="图标（Emoji）" prop="icon">
          <div class="icon-input-row">
            <el-input
              v-model="form.icon"
              placeholder="选填，直接输入一个 Emoji，如 🚀"
              maxlength="16"
              show-word-limit
            />
            <span class="icon-preview" :class="{ empty: !form.icon.trim() }" title="图标预览">
              {{ form.icon.trim() || '—' }}
            </span>
          </div>
          <div class="form-hint">选填，直接输入 Emoji 即可；未填写时列表不展示图标</div>
        </el-form-item>
        <el-form-item label="所属学科" prop="subjectId">
          <el-select v-model="form.subjectId" placeholder="请选择所属学科" filterable style="width: 100%">
            <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
          </el-select>
          <div v-if="subjectChanged" class="form-hint warn-hint">修改所属学科后，已编排的课程将被清空，需要重新编排</div>
        </el-form-item>
        <el-form-item label="封面图" prop="coverImageUrl">
          <ImageUploader v-model="form.coverImageUrl" :width="200" :height="112" />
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
          <div class="form-hint">新建默认下架；路线还需所属学科上架后学员端才可见</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 课程编排 -->
    <el-dialog
      v-model="arrangeVisible"
      :title="`课程编排 · ${arrangingRoute?.name ?? ''}`"
      width="640px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-loading="arrangeLoading" class="arrange-body">
        <el-alert
          :title="`所属学科：${arrangingRoute?.subjectName ?? ''}。只能编排归属该学科的课程，下方顺序即学员端展示顺序。`"
          type="info"
          :closable="false"
          show-icon
        />

        <div class="arrange-section">
          <div class="section-title">已编排课程（{{ selectedCourses.length }}）</div>
          <div v-if="selectedCourses.length === 0" class="empty-box">暂未编排课程，请从下方添加</div>
          <ul v-else class="stage-list">
            <li v-for="(item, index) in selectedCourses" :key="item.courseId" class="stage-item">
              <span class="order-badge">{{ index + 1 }}</span>
              <span class="stage-name">{{ item.name }}</span>
              <span class="stage-actions">
                <el-button link type="primary" size="small" :disabled="index === 0" :icon="Top" @click="moveCourse(index, -1)">
                  上移
                </el-button>
                <el-button
                  link
                  type="primary"
                  size="small"
                  :disabled="index === selectedCourses.length - 1"
                  :icon="Bottom"
                  @click="moveCourse(index, 1)"
                >
                  下移
                </el-button>
                <el-button link type="danger" size="small" :icon="Delete" @click="removeCourse(index)">移除</el-button>
              </span>
            </li>
          </ul>
        </div>

        <div class="arrange-section">
          <div class="section-title">添加课程</div>
          <div class="add-row">
            <el-select
              v-model="addCourseId"
              placeholder="选择归属本学科的课程"
              filterable
              style="flex: 1"
              :disabled="availableCourses.length === 0"
            >
              <el-option v-for="course in availableCourses" :key="course.id" :label="course.name" :value="course.id">
                <span>{{ course.name }}</span>
                <span class="option-sub">{{ course.status === 'on' ? '上架' : '下架' }}</span>
              </el-option>
            </el-select>
            <el-button type="primary" :icon="Plus" :disabled="!addCourseId" @click="addCourse">添加</el-button>
          </div>
          <div v-if="!arrangeLoading && availableCourses.length === 0" class="form-hint">
            该学科下暂无可添加的课程（课程可能已全部编排，或尚未归属该学科）
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="arrangeVisible = false">取消</el-button>
        <el-button type="primary" :loading="arrangeSaving" @click="saveArrange">保存编排</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.name-text {
  font-weight: 600;
  color: var(--ink);
}

.name-line {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.row-icon {
  font-size: 18px;
  line-height: 1;
  flex: none;
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.warn-hint {
  color: var(--amber);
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

.route-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.cover-thumb {
  flex: none;
  width: 72px;
  height: 44px;
  border-radius: 8px;
  overflow: hidden;
  background: #eef2ff;
  color: #818cf8;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.arrange-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 120px;
}

.arrange-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.section-title {
  font-weight: 600;
  color: var(--ink-2);
  font-size: 13px;
}

.empty-box {
  padding: 18px;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
  background: #f8fafc;
  border: 1px dashed var(--line-2);
  border-radius: 10px;
}

.stage-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stage-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
}

.order-badge {
  flex: none;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--primary-50);
  color: var(--primary);
  font-weight: 600;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.stage-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ink);
  font-weight: 500;
}

.stage-actions {
  flex: none;
  display: inline-flex;
  align-items: center;
}

.add-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.option-sub {
  float: right;
  color: var(--muted);
  font-size: 12px;
  margin-left: 12px;
}
</style>
