<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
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
import { DIFFICULTY_OPTIONS, QUESTION_TYPE_OPTIONS } from '@/utils/dict'
import { fetchSubjects, type SubjectItem } from '@/api/subject'
import { fetchStages, type StageItem } from '@/api/stage'
import {
  batchDeleteQuestions,
  createQuestion,
  deleteQuestion,
  fetchQuestionDetail,
  fetchQuestions,
  importQuestions,
  updateQuestion,
  type DifficultyLevel,
  type QuestionImportResult,
  type QuestionListItem,
  type QuestionSavePayload,
  type QuestionType,
} from '@/api/question'

const OPTION_KEYS = ['A', 'B', 'C', 'D', 'E', 'F']

function optionKey(index: number): string {
  return OPTION_KEYS[index] ?? ''
}

function typeTagType(type: QuestionType): 'primary' | 'success' | 'warning' | 'info' {
  switch (type) {
    case 'judge':
      return 'info'
    case 'single':
      return 'primary'
    case 'multi':
      return 'warning'
    default:
      return 'success'
  }
}

function typeLabel(type: QuestionType): string {
  return QUESTION_TYPE_OPTIONS.find((item) => item.value === type)?.label ?? type
}

function levelLabel(level: DifficultyLevel): string {
  return DIFFICULTY_OPTIONS.find((item) => item.value === level)?.label ?? level
}

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const subjectFilter = ref('')
const stageFilter = ref('')
const typeFilter = ref<QuestionType | ''>('')
const levelFilter = ref<DifficultyLevel | ''>('')
const list = ref<QuestionListItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

const subjectOptions = ref<SubjectItem[]>([])
const filterStageOptions = ref<StageItem[]>([])

async function loadSubjectOptions(): Promise<void> {
  try {
    const result = await fetchSubjects({ page: 1, size: 50 })
    subjectOptions.value = result.list
  } catch {
    subjectOptions.value = []
  }
}

async function loadFilterStages(subjectId: string): Promise<void> {
  if (!subjectId) {
    filterStageOptions.value = []
    return
  }
  try {
    const result = await fetchStages(subjectId, { page: 1, size: 50 })
    filterStageOptions.value = result.list
  } catch {
    filterStageOptions.value = []
  }
}

function handleSubjectFilterChange(): void {
  stageFilter.value = ''
  void loadFilterStages(subjectFilter.value)
  handleSearch()
}

async function loadQuestions(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchQuestions({
      keyword: keyword.value.trim() || undefined,
      subjectId: subjectFilter.value || undefined,
      stageId: stageFilter.value || undefined,
      type: typeFilter.value || undefined,
      level: levelFilter.value || undefined,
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
  stageFilter.value = ''
  typeFilter.value = ''
  levelFilter.value = ''
  filterStageOptions.value = []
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
const importResult = ref<QuestionImportResult | null>(null)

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
    const result = await importQuestions(importFile.value)
    importResult.value = result
    if (result.failCount === 0) {
      ElMessage.success(`导入成功 ${result.successCount} 道题目`)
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
interface FormOption {
  content: string
  images: string[]
}

const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingQuestion = ref<QuestionListItem | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const formStageOptions = ref<StageItem[]>([])

const form = reactive({
  subjectId: '',
  stageId: '',
  type: 'single' as QuestionType,
  level: 'basic' as DifficultyLevel,
  stem: '',
  analysis: '',
  judgeAnswer: '' as '' | 'T' | 'F',
  singleAnswer: '',
  multiAnswers: [] as string[],
  options: [] as FormOption[],
  referenceAnswer: '',
  scoringPoints: '',
  stemImages: [] as string[],
  analysisImages: [] as string[],
  referenceImages: [] as string[],
  pointsImages: [] as string[],
  sortOrder: 1,
})

const isJudge = computed(() => form.type === 'judge')
const isSingle = computed(() => form.type === 'single')
const isMulti = computed(() => form.type === 'multi')
const isShort = computed(() => form.type === 'short')
const hasOptions = computed(() => isSingle.value || isMulti.value)

const rules: FormRules = {
  subjectId: [{ required: true, message: '请选择所属学科', trigger: 'change' }],
  stageId: [{ required: true, message: '请选择所属阶段', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  level: [{ required: true, message: '请选择难度', trigger: 'change' }],
  stem: [
    { required: true, message: '请输入题干', trigger: 'blur' },
    { max: 10000, message: '题干长度不能超过 10000 个字符', trigger: 'blur' },
  ],
  analysis: [
    { required: true, message: '请输入解析', trigger: 'blur' },
    { max: 10000, message: '解析长度不能超过 10000 个字符', trigger: 'blur' },
  ],
  sortOrder: [{ required: true, message: '请输入排序号', trigger: 'change' }],
}

function defaultOptions(): FormOption[] {
  return [
    { content: '', images: [] },
    { content: '', images: [] },
  ]
}

function resetForm(): void {
  form.subjectId = ''
  form.stageId = ''
  form.type = 'single'
  form.level = 'basic'
  form.stem = ''
  form.analysis = ''
  form.judgeAnswer = ''
  form.singleAnswer = ''
  form.multiAnswers = []
  form.options = defaultOptions()
  form.referenceAnswer = ''
  form.scoringPoints = ''
  form.stemImages = []
  form.analysisImages = []
  form.referenceImages = []
  form.pointsImages = []
  form.sortOrder = 1
}

/** 用户切换题型时清空与题型相关的答案 / 选项 / 简答字段 */
function handleTypeChange(): void {
  form.judgeAnswer = ''
  form.singleAnswer = ''
  form.multiAnswers = []
  form.referenceAnswer = ''
  form.scoringPoints = ''
  form.referenceImages = []
  form.pointsImages = []
  form.options = hasOptions.value ? defaultOptions() : []
}

async function loadFormStages(subjectId: string): Promise<void> {
  if (!subjectId) {
    formStageOptions.value = []
    return
  }
  try {
    const result = await fetchStages(subjectId, { page: 1, size: 50 })
    formStageOptions.value = result.list
  } catch {
    formStageOptions.value = []
  }
}

function handleFormSubjectChange(): void {
  form.stageId = ''
  void loadFormStages(form.subjectId)
}

function addOption(): void {
  if (form.options.length >= OPTION_KEYS.length) {
    return
  }
  form.options.push({ content: '', images: [] })
}

function removeOption(index: number): void {
  if (form.options.length <= 2) {
    ElMessage.warning('选项至少保留 2 个')
    return
  }
  form.options.splice(index, 1)
  // 正确答案按选项索引记录，移除后同步调整索引
  if (form.singleAnswer === String(index)) {
    form.singleAnswer = ''
  } else if (form.singleAnswer && Number(form.singleAnswer) > index) {
    form.singleAnswer = String(Number(form.singleAnswer) - 1)
  }
  form.multiAnswers = form.multiAnswers
    .filter((key) => key !== String(index))
    .map((key) => String(Number(key) > index ? Number(key) - 1 : Number(key)))
}

async function openCreateDialog(): Promise<void> {
  dialogMode.value = 'create'
  editingQuestion.value = null
  resetForm()
  form.subjectId = subjectFilter.value || ''
  dialogVisible.value = true
  if (form.subjectId) {
    await loadFormStages(form.subjectId)
    if (stageFilter.value && formStageOptions.value.some((stage) => stage.id === stageFilter.value)) {
      form.stageId = stageFilter.value
    }
  }
}

async function openEditDialog(row: QuestionListItem): Promise<void> {
  try {
    const detail = await fetchQuestionDetail(row.id)
    dialogMode.value = 'edit'
    editingQuestion.value = row
    resetForm()
    form.subjectId = detail.subjectId
    form.type = detail.type
    form.level = detail.level
    form.stem = detail.stem
    form.analysis = detail.analysis
    form.sortOrder = detail.sortOrder
    form.stemImages = [...(detail.assets.stem ?? [])]
    form.analysisImages = [...(detail.assets.analysis ?? [])]
    if (detail.type === 'judge') {
      form.judgeAnswer = detail.correctOptionKeys[0] === 'F' ? 'F' : 'T'
    } else if (detail.type === 'single' || detail.type === 'multi') {
      form.options = detail.options.map((option) => ({
        content: option.content,
        images: [...(detail.assets.options?.[option.optionKey] ?? [])],
      }))
      const correctIndexes = detail.correctOptionKeys
        .map((key) => detail.options.findIndex((option) => option.optionKey === key))
        .filter((index) => index >= 0)
        .map((index) => String(index))
      if (detail.type === 'single') {
        form.singleAnswer = correctIndexes[0] ?? ''
      } else {
        form.multiAnswers = correctIndexes
      }
    } else if (detail.type === 'short') {
      form.referenceAnswer = detail.referenceAnswer ?? ''
      form.scoringPoints = detail.scoringPoints ?? ''
      form.referenceImages = [...(detail.assets.reference ?? [])]
      form.pointsImages = [...(detail.assets.points ?? [])]
    }
    dialogVisible.value = true
    formRef.value?.clearValidate()
    await loadFormStages(detail.subjectId)
    form.stageId = detail.stageId
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

function buildPayload(): QuestionSavePayload | null {
  const payload: QuestionSavePayload = {
    stageId: form.stageId,
    type: form.type,
    level: form.level,
    stem: form.stem.trim(),
    analysis: form.analysis.trim(),
    sortOrder: form.sortOrder,
  }
  const assets: NonNullable<QuestionSavePayload['assets']> = {}

  if (isJudge.value) {
    if (!form.judgeAnswer) {
      ElMessage.warning('请选择判断题的正确答案')
      return null
    }
    payload.correctOptionKeys = [form.judgeAnswer]
  } else if (hasOptions.value) {
    if (form.options.length < 2 || form.options.length > OPTION_KEYS.length) {
      ElMessage.warning('选项数量需为 2～6 个')
      return null
    }
    const contents = form.options.map((option) => option.content.trim())
    const emptyIndex = contents.findIndex((content) => !content)
    if (emptyIndex >= 0) {
      ElMessage.warning(`请填写选项 ${optionKey(emptyIndex)} 的内容`)
      return null
    }
    payload.options = form.options.map((option, index) => ({
      optionKey: optionKey(index),
      content: option.content.trim(),
    }))
    if (isSingle.value) {
      if (!form.singleAnswer) {
        ElMessage.warning('请选择单选题的正确答案')
        return null
      }
      payload.correctOptionKeys = [optionKey(Number(form.singleAnswer))]
    } else {
      if (form.multiAnswers.length < 2) {
        ElMessage.warning('多选题至少选择 2 个正确选项')
        return null
      }
      payload.correctOptionKeys = [...form.multiAnswers]
        .map((key) => Number(key))
        .sort((a, b) => a - b)
        .map(optionKey)
    }
    const optionAssets: Record<string, string[]> = {}
    form.options.forEach((option, index) => {
      if (option.images.length > 0) {
        optionAssets[optionKey(index)] = [...option.images]
      }
    })
    if (Object.keys(optionAssets).length > 0) {
      assets.options = optionAssets
    }
  } else if (isShort.value) {
    if (!form.referenceAnswer.trim()) {
      ElMessage.warning('请输入参考答案')
      return null
    }
    if (!form.scoringPoints.trim()) {
      ElMessage.warning('请输入评分要点')
      return null
    }
    payload.referenceAnswer = form.referenceAnswer.trim()
    payload.scoringPoints = form.scoringPoints.trim()
    if (form.referenceImages.length > 0) {
      assets.reference = [...form.referenceImages]
    }
    if (form.pointsImages.length > 0) {
      assets.points = [...form.pointsImages]
    }
  }

  if (form.stemImages.length > 0) {
    assets.stem = [...form.stemImages]
  }
  if (form.analysisImages.length > 0) {
    assets.analysis = [...form.analysisImages]
  }
  if (Object.keys(assets).length > 0) {
    payload.assets = assets
  }
  return payload
}

async function submitForm(): Promise<void> {
  if (submitting.value) {
    return
  }
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  const payload = buildPayload()
  if (!payload) {
    return
  }
  submitting.value = true
  try {
    if (dialogMode.value === 'create') {
      await createQuestion(payload)
      ElMessage.success('题目已创建')
    } else if (editingQuestion.value) {
      await updateQuestion(editingQuestion.value.id, payload)
      ElMessage.success('题目已保存')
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
async function handleDelete(question: QuestionListItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除题目「${question.stem.slice(0, 30)}${question.stem.length > 30 ? '…' : ''}」吗？删除后不可恢复；若已有学员作答或错题记录将无法删除。`,
      '删除题目',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteQuestion(question.id)
    ElMessage.success('题目已删除')
    await loadQuestions()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 批量删除 ----------------
const selectedRows = ref<QuestionListItem[]>([])
const batchResultVisible = ref(false)
const batchResult = ref<BatchDeleteResult | null>(null)

function handleSelectionChange(rows: QuestionListItem[]): void {
  selectedRows.value = rows
}

async function handleBatchDelete(): Promise<void> {
  if (selectedRows.value.length === 0) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定删除选中的 ${selectedRows.value.length} 道题目吗？删除后不可恢复；已有学员作答或错题记录的题目将被跳过。`,
      '批量删除题目',
      { confirmButtonText: '批量删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    const result = await batchDeleteQuestions(selectedRows.value.map((item) => item.id))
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
        <h1>刷题题库</h1>
        <div class="sub">题目归属于阶段，按题型动态维护选项、正确答案、参考答案、评分要点与配图，支持 Excel 批量导入；导入或新增后即可直接使用</div>
      </div>
      <div class="page-actions">
        <el-button v-perm="'question:add'" :icon="UploadFilled" @click="openImportDialog">批量导入</el-button>
        <el-button v-perm="'question:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增题目</el-button>
      </div>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索题干关键字"
          clearable
          style="width: 190px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select
          v-model="subjectFilter"
          placeholder="全部学科"
          clearable
          filterable
          style="width: 140px"
          @change="handleSubjectFilterChange"
        >
          <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
        </el-select>
        <el-select
          v-model="stageFilter"
          placeholder="全部阶段"
          clearable
          filterable
          style="width: 140px"
          :disabled="!subjectFilter"
          @change="handleSearch"
        >
          <el-option v-for="stage in filterStageOptions" :key="stage.id" :label="stage.name" :value="stage.id" />
        </el-select>
        <el-select v-model="typeFilter" placeholder="全部题型" clearable style="width: 120px" @change="handleSearch">
          <el-option v-for="item in QUESTION_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="levelFilter" placeholder="全部难度" clearable style="width: 120px" @change="handleSearch">
          <el-option v-for="item in DIFFICULTY_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <el-button
          v-perm="'question:delete'"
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
        <el-table-column label="题干" min-width="300">
          <template #default="{ row }">
            <div class="stem-text" :title="row.stem">{{ row.stem }}</div>
          </template>
        </el-table-column>
        <el-table-column label="学科 / 阶段" min-width="160">
          <template #default="{ row }">
            <div>{{ row.subjectName }}</div>
            <div class="cell-sub">{{ row.stageName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="题型" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="typeTagType(row.type)" effect="light" size="small">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="难度" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.level === 'advanced' ? 'warning' : 'info'" effect="plain" size="small">
              {{ levelLabel(row.level) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序号" width="80" align="center" />
        <el-table-column label="更新时间" width="165">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.updatedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'question:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'question:delete'" link type="danger" size="small" @click="handleDelete(row)">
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

    <!-- 新增 / 编辑题目 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增题目' : '编辑题目'"
      width="820px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" hide-required-asterisk>
        <div class="form-row">
          <el-form-item label="所属学科" prop="subjectId" class="form-col">
            <el-select
              v-model="form.subjectId"
              placeholder="请选择所属学科"
              filterable
              style="width: 100%"
              @change="handleFormSubjectChange"
            >
              <el-option v-for="subject in subjectOptions" :key="subject.id" :label="subject.name" :value="subject.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="所属阶段" prop="stageId" class="form-col">
            <el-select
              v-model="form.stageId"
              :placeholder="form.subjectId ? '请选择所属阶段' : '请先选择学科'"
              filterable
              style="width: 100%"
              :disabled="!form.subjectId"
            >
              <el-option v-for="stage in formStageOptions" :key="stage.id" :label="stage.name" :value="stage.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="题型" prop="type" class="form-col">
            <el-select v-model="form.type" style="width: 100%" @change="handleTypeChange">
              <el-option v-for="item in QUESTION_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="难度" prop="level" class="form-col">
            <el-radio-group v-model="form.level">
              <el-radio v-for="item in DIFFICULTY_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="排序号" prop="sortOrder" class="form-col">
            <el-input-number v-model="form.sortOrder" :min="1" :max="999" :step="1" style="width: 100%" />
            <div class="form-hint">阶段内练习取题顺序，数值越小越靠前</div>
          </el-form-item>
        </div>

        <el-form-item label="题干" prop="stem">
          <el-input
            v-model="form.stem"
            type="textarea"
            :rows="3"
            placeholder="请输入题干文本"
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="题干配图">
          <MultiImageUploader v-model="form.stemImages" :width="88" :height="66" />
        </el-form-item>

        <el-form-item label="解析" prop="analysis">
          <el-input
            v-model="form.analysis"
            type="textarea"
            :rows="3"
            placeholder="请输入解析文本"
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="解析配图">
          <MultiImageUploader v-model="form.analysisImages" :width="88" :height="66" />
        </el-form-item>

        <!-- 判断题 -->
        <template v-if="isJudge">
          <el-form-item label="正确答案">
            <el-radio-group v-model="form.judgeAnswer">
              <el-radio value="T">正确</el-radio>
              <el-radio value="F">错误</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>

        <!-- 单选题 / 多选题 -->
        <template v-if="hasOptions">
          <el-form-item label="选项（2～6 个）">
            <div class="option-list">
              <div v-for="(option, index) in form.options" :key="index" class="option-item">
                <div class="option-row">
                  <span class="option-key">{{ optionKey(index) }}</span>
                  <el-input
                    v-model="option.content"
                    :placeholder="`请输入选项 ${optionKey(index)} 的内容`"
                    maxlength="500"
                    show-word-limit
                  />
                  <el-button link type="danger" :disabled="form.options.length <= 2" @click="removeOption(index)">
                    删除
                  </el-button>
                </div>
                <div class="option-images">
                  <span class="sub-label">选项配图</span>
                  <MultiImageUploader v-model="option.images" :width="76" :height="56" hint="选填" />
                </div>
              </div>
              <el-button v-if="form.options.length < 6" link type="primary" :icon="Plus" @click="addOption">
                添加选项（最多 6 个）
              </el-button>
            </div>
          </el-form-item>
          <el-form-item :label="isSingle ? '正确答案（单选）' : '正确答案（多选，至少 2 个）'">
            <el-radio-group v-if="isSingle" v-model="form.singleAnswer">
              <el-radio v-for="(option, index) in form.options" :key="index" :value="String(index)">
                {{ optionKey(index) }}. {{ option.content.trim() || '（未填写）' }}
              </el-radio>
            </el-radio-group>
            <el-checkbox-group v-else v-model="form.multiAnswers">
              <el-checkbox v-for="(option, index) in form.options" :key="index" :value="String(index)">
                {{ optionKey(index) }}. {{ option.content.trim() || '（未填写）' }}
              </el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </template>

        <!-- 简答题 -->
        <template v-if="isShort">
          <el-form-item label="参考答案">
            <el-input
              v-model="form.referenceAnswer"
              type="textarea"
              :rows="4"
              placeholder="请输入参考答案"
              maxlength="10000"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="参考答案配图">
            <MultiImageUploader v-model="form.referenceImages" :width="88" :height="66" />
          </el-form-item>
          <el-form-item label="评分要点">
            <el-input
              v-model="form.scoringPoints"
              type="textarea"
              :rows="4"
              placeholder="请输入评分要点（供 AI 批改使用）"
              maxlength="10000"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="评分要点配图">
            <MultiImageUploader v-model="form.pointsImages" :width="88" :height="66" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 批量导入题目 -->
    <el-dialog
      v-model="importVisible"
      title="批量导入题目"
      width="700px"
      :close-on-click-modal="false"
      @closed="resetImportState"
    >
      <el-alert type="info" :closable="false" show-icon class="import-tip">
        <template #title>
          Excel 首行为表头，需包含列：题干、学科、阶段、题型、难度、正确答案、解析；<br />
          单选 / 多选需包含「选项A ~ 选项F」（从 A 开始连续填写，2～6 个，正确答案如 A,B,C）；判断题正确答案填 正确 / 错误（或 T / F）；<br />
          简答题参考答案取「正确答案」列，评分要点与参考答案相同；难度：简单→基础，中等 / 困难→进阶；「标签」列忽略；<br />
          学科或阶段不存在、题型与选项/答案不匹配的行会被跳过并列入失败明细。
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
          <el-table-column prop="stem" label="题干" min-width="220" show-overflow-tooltip />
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

    <BatchDeleteResultDialog v-model="batchResultVisible" :result="batchResult" title="批量删除题目结果" />
  </div>
</template>

<style scoped>
.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.stem-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.5;
  color: var(--ink);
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

.form-row {
  display: flex;
  gap: 16px;
}

.form-col {
  flex: 1;
  min-width: 0;
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

.option-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafbff;
}

.option-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-key {
  flex: none;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: var(--primary-50);
  color: var(--primary);
  font-weight: 600;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.option-images {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 34px;
}

.sub-label {
  color: var(--muted);
  font-size: 12px;
}

.option-images :deep(.form-hint) {
  display: none;
}
</style>
