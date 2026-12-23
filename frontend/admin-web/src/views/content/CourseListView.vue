<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  ElMessage,
  ElMessageBox,
  type FormInstance,
  type FormRules,
  type UploadFile,
  type UploadUserFile,
} from 'element-plus'
import { Plus, Refresh, Search, UploadFilled } from '@element-plus/icons-vue'
import ImageUploader from '@/components/ImageUploader.vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { CONTENT_STATUS_OPTIONS } from '@/utils/dict'
import { fetchSubjects, type ContentStatus, type SubjectItem } from '@/api/subject'
import {
  createCourse,
  deleteCourse,
  fetchCourses,
  importCourses,
  updateCourse,
  updateCourseStatus,
  type CourseImportResult,
  type CourseItem,
} from '@/api/course'

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const subjectFilter = ref('')
const statusFilter = ref<ContentStatus | ''>('')
const list = ref<CourseItem[]>([])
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

async function loadCourses(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchCourses({
      keyword: keyword.value.trim() || undefined,
      subjectId: subjectFilter.value || undefined,
      status: statusFilter.value || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadCourses()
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
  void loadCourses()
}

function handleReset(): void {
  keyword.value = ''
  subjectFilter.value = ''
  statusFilter.value = ''
  resetPage()
  void loadCourses()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadCourses()
}

/** B 站封面图防盗链：统一升级为 HTTPS，并配合 img 的 no-referrer 策略加载 */
function resolveCoverUrl(url: string | null): string {
  if (!url) {
    return ''
  }
  return url.replace(/^http:\/\/([^/]*\.(?:hdslb|bilibili)\.com)/i, 'https://$1')
}

onMounted(() => {
  void loadSubjectOptions()
  void loadCourses()
})

// ---------------- 新增 / 编辑弹窗 ----------------
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingCourse = ref<CourseItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  subjectIds: [] as string[],
  name: '',
  link: '',
  coverImageUrl: null as string | null,
  upName: '',
  duration: '',
  description: '',
  sortOrder: 1,
  status: 'off' as ContentStatus,
})

const rules: FormRules = {
  subjectIds: [{ type: 'array', required: true, message: '请至少选择一个所属学科', trigger: 'change' }],
  name: [
    { required: true, message: '请输入课程名称', trigger: 'blur' },
    { max: 100, message: '课程名称长度不能超过 100 个字符', trigger: 'blur' },
  ],
  link: [
    { required: true, message: '请输入 B 站视频链接或 BV 号', trigger: 'blur' },
    { max: 500, message: '链接长度不能超过 500 个字符', trigger: 'blur' },
  ],
  upName: [{ max: 50, message: 'UP 主长度不能超过 50 个字符', trigger: 'blur' }],
  duration: [{ max: 16, message: '时长长度不能超过 16 个字符', trigger: 'blur' }],
  description: [{ max: 500, message: '简介长度不能超过 500 个字符', trigger: 'blur' }],
  sortOrder: [{ required: true, message: '请输入排序号', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetForm(): void {
  form.subjectIds = []
  form.name = ''
  form.link = ''
  form.coverImageUrl = null
  form.upName = ''
  form.duration = ''
  form.description = ''
  form.sortOrder = 1
  form.status = 'off'
}

function openCreateDialog(): void {
  dialogMode.value = 'create'
  editingCourse.value = null
  resetForm()
  form.subjectIds = subjectFilter.value ? [subjectFilter.value] : []
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEditDialog(course: CourseItem): void {
  dialogMode.value = 'edit'
  editingCourse.value = course
  resetForm()
  form.subjectIds = course.subjects.map((subject) => subject.id)
  form.name = course.name
  // 用规范播放地址回填，保存时服务端重新解析出同一个 bv_id
  form.link = course.videoUrl
  form.coverImageUrl = course.coverImageUrl
  form.upName = course.upName ?? ''
  form.duration = course.duration ?? ''
  form.description = course.description ?? ''
  form.sortOrder = course.sortOrder
  form.status = course.status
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
      subjectIds: form.subjectIds,
      name: form.name.trim(),
      link: form.link.trim(),
      coverImageUrl: form.coverImageUrl || null,
      upName: form.upName.trim() || null,
      duration: form.duration.trim() || null,
      description: form.description.trim() || null,
      sortOrder: form.sortOrder,
      status: form.status,
    }
    if (dialogMode.value === 'create') {
      await createCourse(payload)
      ElMessage.success('课程已创建')
    } else if (editingCourse.value) {
      await updateCourse(editingCourse.value.id, payload)
      ElMessage.success('课程已保存')
    }
    dialogVisible.value = false
    await loadCourses()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

// ---------------- 批量导入 ----------------
const importVisible = ref(false)
const importSubmitting = ref(false)
const importFile = ref<File | null>(null)
const importFileList = ref<UploadUserFile[]>([])
const importResult = ref<CourseImportResult | null>(null)

function resetImportState(): void {
  importFile.value = null
  importFileList.value = []
  importResult.value = null
}

function openImportDialog(): void {
  resetImportState()
  importVisible.value = true
}

function handleImportFileChange(uploadFile: UploadFile): void {
  importFile.value = uploadFile.raw ?? null
  importResult.value = null
}

function handleImportFileRemove(): void {
  importFile.value = null
}

async function submitImport(): Promise<void> {
  if (importSubmitting.value) {
    return
  }
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的 Excel 文件')
    return
  }
  importSubmitting.value = true
  try {
    const result = await importCourses(importFile.value)
    importResult.value = result
    if (result.failCount === 0) {
      ElMessage.success(`导入成功 ${result.successCount} 条课程`)
    } else if (result.successCount > 0) {
      ElMessage.warning(`导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`)
    } else {
      ElMessage.error(`导入失败：${result.failCount} 条均未导入，请查看失败明细`)
    }
    if (result.successCount > 0) {
      await loadCourses()
    }
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    importSubmitting.value = false
  }
}

// ---------------- 上下架 / 删除 ----------------
async function handleToggleStatus(course: CourseItem): Promise<void> {
  const nextStatus: ContentStatus = course.status === 'on' ? 'off' : 'on'
  if (nextStatus === 'off') {
    try {
      await ElMessageBox.confirm(
        `下架后课程「${course.name}」在学员端不可见、不可学习（学员历史记录不受影响），确定下架吗？`,
        '下架课程',
        { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateCourseStatus(course.id, nextStatus)
    ElMessage.success(nextStatus === 'on' ? `已上架课程「${course.name}」` : `已下架课程「${course.name}」`)
    await loadCourses()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

async function handleDelete(course: CourseItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除课程「${course.name}」吗？删除后不可恢复；若已被学员学习或被学习路线引用将无法删除，请改为下架。`,
      '删除课程',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteCourse(course.id)
    ElMessage.success('课程已删除')
    await loadCourses()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>B 站课程库</h1>
        <div class="sub">课程可归属多个学科，录入 B 站链接或 BV 号后由服务端解析规范化为 12 位 BV 号</div>
      </div>
      <div class="page-actions">
        <el-button v-perm="'course:add'" :icon="UploadFilled" @click="openImportDialog">批量导入</el-button>
        <el-button v-perm="'course:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增课程</el-button>
      </div>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索课程名称"
          clearable
          style="width: 200px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select
          v-model="subjectFilter"
          placeholder="全部学科"
          clearable
          filterable
          style="width: 160px"
          @change="handleSearch"
        >
          <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="handleSearch">
          <el-option v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column label="课程名称" min-width="260">
          <template #default="{ row }">
            <div class="course-cell">
              <div class="cover-thumb">
                <img v-if="row.coverImageUrl" :src="resolveCoverUrl(row.coverImageUrl)" alt="课程封面" referrerpolicy="no-referrer" />
                <span v-else>无封面</span>
              </div>
              <div class="course-info">
                <strong class="name-text">{{ row.name }}</strong>
                <div class="cell-sub">
                  <a
                    :href="row.videoUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="bv-link"
                    title="在新窗口打开 B 站视频"
                  >
                    {{ row.bvId }} ↗
                  </a>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="所属学科" min-width="180">
          <template #default="{ row }">
            <div v-if="row.subjects.length > 0" class="subject-tags">
              <el-tag v-for="subject in row.subjects" :key="subject.id" size="small" effect="light">
                {{ subject.name }}
              </el-tag>
            </div>
            <span v-else class="muted-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="UP 主" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <span :class="{ 'muted-text': !row.upName }">{{ row.upName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="时长" width="90" align="center">
          <template #default="{ row }">
            <span :class="{ 'muted-text': !row.duration }">{{ row.duration || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序号" width="80" align="center" />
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'course:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'course:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'on' ? '下架' : '上架' }}
              </el-button>
              <el-button v-perm="'course:delete'" link type="danger" size="small" @click="handleDelete(row)">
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

    <!-- 新增 / 编辑课程 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增课程' : '编辑课程'"
      width="640px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <el-form-item label="所属学科" prop="subjectIds">
          <el-select
            v-model="form.subjectIds"
            placeholder="可选择一个或多个所属学科"
            filterable
            multiple
            style="width: 100%"
          >
            <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
          </el-select>
          <div class="form-hint">一门课程可同时归属多个学科</div>
        </el-form-item>
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入课程名称" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="B 站视频链接或 BV 号" prop="link">
          <el-input
            v-model="form.link"
            placeholder="如 https://www.bilibili.com/video/BV1xx411c7mD 或 BV1xx411c7mD"
            maxlength="500"
          />
          <div class="form-hint">保存时由服务端解析并规范化为 12 位 BV 号，无法识别将提示错误</div>
        </el-form-item>
        <el-form-item label="封面图" prop="coverImageUrl">
          <ImageUploader v-model="form.coverImageUrl" :width="200" :height="112" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="UP 主" prop="upName" class="form-col">
            <el-input v-model="form.upName" placeholder="选填" maxlength="50" />
          </el-form-item>
          <el-form-item label="时长" prop="duration" class="form-col">
            <el-input v-model="form.duration" placeholder="选填，如 32:15 或 900分钟" maxlength="16" />
          </el-form-item>
        </div>
        <el-form-item label="简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="选填，简要介绍该课程"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="排序号" prop="sortOrder" class="form-col">
            <el-input-number v-model="form.sortOrder" :min="1" :max="999" :step="1" style="width: 100%" />
            <div class="form-hint">全局展示顺序，数值越小越靠前</div>
          </el-form-item>
          <el-form-item label="状态" prop="status" class="form-col">
            <el-radio-group v-model="form.status">
              <el-radio v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </el-radio>
            </el-radio-group>
            <div class="form-hint">新建默认下架</div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 批量导入课程 -->
    <el-dialog
      v-model="importVisible"
      title="批量导入课程"
      width="680px"
      :close-on-click-modal="false"
      @closed="resetImportState"
    >
      <el-alert type="info" :closable="false" show-icon class="import-tip">
        <template #title>
          Excel 首行为表头，需包含列：课程名称、所属学科、来源、时长（分钟）、BV号、封面、播放链接；<br />
          所属学科支持用中英文逗号 / 顿号分隔多个学科；来源仅支持 B 站；学科不存在、BV 号重复的行会被跳过并列入失败明细。
        </template>
      </el-alert>
      <el-upload
        drag
        action="#"
        accept=".xlsx,.xls"
        :auto-upload="false"
        :limit="1"
        v-model:file-list="importFileList"
        :on-change="handleImportFileChange"
        :on-remove="handleImportFileRemove"
        :disabled="importSubmitting"
      >
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将 Excel 文件拖到此处，或 <em>点击选择文件</em></div>
        <template #tip>
          <div class="el-upload__tip">仅支持 .xlsx / .xls 格式，文件大小不超过 10MB，单次最多 1000 条</div>
        </template>
      </el-upload>

      <div v-if="importResult" class="import-result">
        <div class="import-summary">
          共 {{ importResult.totalCount }} 条：
          <span class="success-text">成功 {{ importResult.successCount }} 条</span>，
          <span class="fail-text">失败 {{ importResult.failCount }} 条</span>
        </div>
        <el-table v-if="importResult.failures.length > 0" :data="importResult.failures" max-height="240" border>
          <el-table-column prop="rowNumber" label="Excel 行号" width="100" align="center" />
          <el-table-column prop="courseName" label="课程名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="reason" label="失败原因" min-width="220" show-overflow-tooltip />
        </el-table>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
        <el-button type="primary" :loading="importSubmitting" :disabled="!importFile" @click="submitImport">
          开始导入
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.name-text {
  font-weight: 600;
  color: var(--ink);
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.subject-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.course-cell {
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

.course-info {
  min-width: 0;
}

.bv-link {
  color: var(--primary);
  font-size: 12px;
}

.bv-link:hover {
  text-decoration: underline;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-col {
  flex: 1;
  min-width: 0;
}

.import-tip {
  margin-bottom: 14px;
}

.import-result {
  margin-top: 16px;
}

.import-summary {
  margin-bottom: 10px;
  color: var(--ink-2);
  font-size: 13px;
}

.success-text {
  color: var(--el-color-success);
  font-weight: 600;
}

.fail-text {
  color: var(--el-color-danger);
  font-weight: 600;
}
</style>
