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
import { Delete, Plus, Refresh, Search, UploadFilled } from '@element-plus/icons-vue'
import BatchDeleteResultDialog from '@/components/BatchDeleteResultDialog.vue'
import MultiImageUploader from '@/components/MultiImageUploader.vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import type { BatchDeleteResult } from '@/types/api'
import { fetchSubjects, type SubjectItem } from '@/api/subject'
import {
  batchDeleteInterviewQuestions,
  createInterviewQuestion,
  deleteInterviewQuestion,
  fetchInterviewQuestionDetail,
  fetchInterviewQuestions,
  importInterviewQuestions,
  updateInterviewQuestion,
  type InterviewQuestionImportResult,
  type InterviewQuestionListItem,
} from '@/api/interviewQuestion'

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const subjectFilter = ref('')
const list = ref<InterviewQuestionListItem[]>([])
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

async function loadQuestions(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchInterviewQuestions({
      keyword: keyword.value.trim() || undefined,
      subjectId: subjectFilter.value || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadQuestions()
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
  void loadQuestions()
}

function handleReset(): void {
  keyword.value = ''
  subjectFilter.value = ''
  resetPage()
  void loadQuestions()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadQuestions()
}

onMounted(() => {
  void loadSubjectOptions()
  void loadQuestions()
})

// ---------------- 批量导入 ----------------
const importVisible = ref(false)
const importSubmitting = ref(false)
const importFile = ref<File | null>(null)
const importFileList = ref<UploadUserFile[]>([])
const importResult = ref<InterviewQuestionImportResult | null>(null)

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
    const result = await importInterviewQuestions(importFile.value)
    importResult.value = result
    if (result.failCount === 0) {
      ElMessage.success(`导入成功 ${result.successCount} 道面试题`)
    } else if (result.successCount > 0) {
      ElMessage.warning(`导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`)
    } else {
      ElMessage.error(`导入失败：${result.failCount} 条均未导入，请查看失败明细`)
    }
    if (result.successCount > 0) {
      await loadQuestions()
    }
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    importSubmitting.value = false
  }
}

// ---------------- 新增 / 编辑弹窗 ----------------
const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingQuestion = ref<InterviewQuestionListItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  subjectId: '',
  content: '',
  images: [] as string[],
  referencePoints: '',
  scoringPoints: '',
})

const rules: FormRules = {
  subjectId: [{ required: true, message: '请选择所属学科', trigger: 'change' }],
  content: [
    { required: true, message: '请输入题目内容', trigger: 'blur' },
    { max: 5000, message: '题目内容长度不能超过 5000 个字符', trigger: 'blur' },
  ],
  referencePoints: [
    { required: true, message: '请输入参考答案要点', trigger: 'blur' },
    { max: 10000, message: '参考答案要点长度不能超过 10000 个字符', trigger: 'blur' },
  ],
  scoringPoints: [
    { required: true, message: '请输入评分要点', trigger: 'blur' },
    { max: 10000, message: '评分要点长度不能超过 10000 个字符', trigger: 'blur' },
  ],
}

function resetForm(): void {
  form.subjectId = ''
  form.content = ''
  form.images = []
  form.referencePoints = ''
  form.scoringPoints = ''
}

function openCreateDialog(): void {
  dialogMode.value = 'create'
  editingQuestion.value = null
  resetForm()
  form.subjectId = subjectFilter.value || ''
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function openEditDialog(row: InterviewQuestionListItem): Promise<void> {
  try {
    const detail = await fetchInterviewQuestionDetail(row.id)
    dialogMode.value = 'edit'
    editingQuestion.value = row
    resetForm()
    form.subjectId = detail.subjectId
    form.content = detail.content
    form.images = [...detail.images]
    form.referencePoints = detail.referencePoints
    form.scoringPoints = detail.scoringPoints
    dialogVisible.value = true
    formRef.value?.clearValidate()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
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
      subjectId: form.subjectId,
      content: form.content.trim(),
      images: form.images.length > 0 ? [...form.images] : undefined,
      referencePoints: form.referencePoints.trim(),
      scoringPoints: form.scoringPoints.trim(),
    }
    if (dialogMode.value === 'create') {
      await createInterviewQuestion(payload)
      ElMessage.success('面试题已创建')
    } else if (editingQuestion.value) {
      await updateInterviewQuestion(editingQuestion.value.id, payload)
      ElMessage.success('面试题已保存')
    }
    dialogVisible.value = false
    await loadQuestions()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

// ---------------- 删除 ----------------
async function handleDelete(question: InterviewQuestionListItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除面试题「${question.content.slice(0, 30)}${question.content.length > 30 ? '…' : ''}」吗？删除后不可恢复；若已被面试记录引用将无法删除。`,
      '删除面试题',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteInterviewQuestion(question.id)
    ElMessage.success('面试题已删除')
    await loadQuestions()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 批量删除 ----------------
const selectedRows = ref<InterviewQuestionListItem[]>([])
const batchResultVisible = ref(false)
const batchResult = ref<BatchDeleteResult | null>(null)

function handleSelectionChange(rows: InterviewQuestionListItem[]): void {
  selectedRows.value = rows
}

async function handleBatchDelete(): Promise<void> {
  if (selectedRows.value.length === 0) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定删除选中的 ${selectedRows.value.length} 道面试题吗？删除后不可恢复；已被面试记录引用的面试题将被跳过。`,
      '批量删除面试题',
      { confirmButtonText: '批量删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    const result = await batchDeleteInterviewQuestions(selectedRows.value.map((item) => item.id))
    selectedRows.value = []
    batchResult.value = result
    batchResultVisible.value = true
    await loadQuestions()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>面试题库</h1>
        <div class="sub">面试题归属于学科，学员开考时按学科抽题数随机抽取；导入或新增后即可直接使用</div>
      </div>
      <div class="page-actions">
        <el-button v-perm="'interview_q:add'" :icon="UploadFilled" @click="openImportDialog">批量导入</el-button>
        <el-button v-perm="'interview_q:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增面试题</el-button>
      </div>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索题目内容"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select
          v-model="subjectFilter"
          placeholder="全部学科"
          clearable
          filterable
          style="width: 170px"
          @change="handleSearch"
        >
          <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <el-button
          v-perm="'interview_q:delete'"
          type="danger"
          plain
          :icon="Delete"
          :disabled="selectedRows.length === 0"
          @click="handleBatchDelete"
        >
          批量删除{{ selectedRows.length > 0 ? `（${selectedRows.length}）` : '' }}
        </el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="44" />
        <el-table-column label="题目内容" min-width="340">
          <template #default="{ row }">
            <div class="content-text" :title="row.content">{{ row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="subjectName" label="所属学科" min-width="130" show-overflow-tooltip />
        <el-table-column label="更新时间" width="165">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.updatedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'interview_q:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'interview_q:delete'" link type="danger" size="small" @click="handleDelete(row)">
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

    <!-- 新增 / 编辑面试题 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增面试题' : '编辑面试题'"
      width="700px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <el-form-item label="所属学科" prop="subjectId">
          <el-select v-model="form.subjectId" placeholder="请选择所属学科" filterable style="width: 100%">
            <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="4"
            placeholder="请输入面试题题目内容"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="题目配图">
          <MultiImageUploader v-model="form.images" :width="88" :height="66" />
        </el-form-item>
        <el-form-item label="参考答案要点" prop="referencePoints">
          <el-input
            v-model="form.referencePoints"
            type="textarea"
            :rows="4"
            placeholder="请输入参考答案要点（评分完成后展示于面试报告）"
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="评分要点" prop="scoringPoints">
          <el-input
            v-model="form.scoringPoints"
            type="textarea"
            :rows="4"
            placeholder="请输入评分要点（供 AI 评分使用）"
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 批量导入面试题 -->
    <el-dialog
      v-model="importVisible"
      title="批量导入面试题"
      width="700px"
      :close-on-click-modal="false"
      @closed="resetImportState"
    >
      <el-alert type="info" :closable="false" show-icon class="import-tip">
        <template #title>
          Excel 首行为表头，需包含列：所属学科、题干、参考答案（难度、主题、标签列会被忽略）；<br />
          参考答案同时作为「参考答案要点」与「评分要点」；成功行直接可用；<br />
          学科不存在、题干或参考答案为空、与已有题目或本批数据完全重复（同学科下题干与参考答案一致）的行会被跳过并列入失败明细。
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
          <el-table-column prop="content" label="题干" min-width="220" show-overflow-tooltip />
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

    <BatchDeleteResultDialog v-model="batchResultVisible" :result="batchResult" title="批量删除面试题结果" />
  </div>
</template>

<style scoped>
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

.content-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.5;
  color: var(--ink);
  white-space: pre-wrap;
}
</style>
