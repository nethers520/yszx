<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import MultiImageUploader from '@/components/MultiImageUploader.vue'
import { usePagination } from '@/composables/usePagination'
import { formatDateTime } from '@/utils/format'
import { CONTENT_STATUS_OPTIONS } from '@/utils/dict'
import { fetchSubjects, type ContentStatus, type SubjectItem } from '@/api/subject'
import {
  createInterviewQuestion,
  deleteInterviewQuestion,
  fetchInterviewQuestionDetail,
  fetchInterviewQuestions,
  updateInterviewQuestion,
  updateInterviewQuestionStatus,
  type InterviewQuestionListItem,
} from '@/api/interviewQuestion'

// ---------------- 筛选与列表 ----------------
const keyword = ref('')
const subjectFilter = ref('')
const statusFilter = ref<ContentStatus | ''>('')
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
      status: statusFilter.value || undefined,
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
  statusFilter.value = ''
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
  status: 'off' as ContentStatus,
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
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetForm(): void {
  form.subjectId = ''
  form.content = ''
  form.images = []
  form.referencePoints = ''
  form.scoringPoints = ''
  form.status = 'off'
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
    form.status = detail.status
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
      status: form.status,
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

// ---------------- 上下架 / 删除 ----------------
async function handleToggleStatus(question: InterviewQuestionListItem): Promise<void> {
  const nextStatus: ContentStatus = question.status === 'on' ? 'off' : 'on'
  if (nextStatus === 'off') {
    try {
      await ElMessageBox.confirm(
        `下架后面试题在学员端将不再被抽到（历史面试记录不受影响），确定下架吗？`,
        '下架面试题',
        { confirmButtonText: '下架', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateInterviewQuestionStatus(question.id, nextStatus)
    ElMessage.success(nextStatus === 'on' ? '面试题已上架' : '面试题已下架')
    await loadQuestions()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

async function handleDelete(question: InterviewQuestionListItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除面试题「${question.content.slice(0, 30)}${question.content.length > 30 ? '…' : ''}」吗？删除后不可恢复；若已被面试记录引用将无法删除，请改为下架。`,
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
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>面试题库</h1>
        <div class="sub">面试题归属于学科，学员开考时按学科抽题数 N 随机抽取上架题目</div>
      </div>
      <el-button v-perm="'interview_q:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增面试题</el-button>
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
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="handleSearch">
          <el-option v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column label="题目内容" min-width="340">
          <template #default="{ row }">
            <div class="content-text" :title="row.content">{{ row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="subjectName" label="所属学科" min-width="130" show-overflow-tooltip />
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
              <el-button v-perm="'interview_q:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button v-perm="'interview_q:toggle'" link type="primary" size="small" @click="handleToggleStatus(row)">
                {{ row.status === 'on' ? '下架' : '上架' }}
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
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio v-for="item in CONTENT_STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
          <div class="form-hint">新建默认下架；上架后学员开考时才会被抽到</div>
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
.muted-text {
  color: var(--muted);
  font-size: 13px;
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
