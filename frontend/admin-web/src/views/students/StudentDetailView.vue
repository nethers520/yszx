<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import { formatDateTime, formatPercent } from '@/utils/format'
import {
  fetchStudentDetail,
  fetchStudentInterviewReport,
  resetStudentPassword,
  updateStudentStatus,
  type InterviewReport,
  type StudentAccountStatus,
  type StudentDetail,
  type StudentInterviewItem,
} from '@/api/studentAdmin'

const route = useRoute()
const router = useRouter()
const studentId = computed(() => String(route.params.studentId ?? ''))

const INTERVIEW_STATUS_LABEL: Record<string, string> = {
  ongoing: '进行中',
  scoring: '评分中',
  done: '已完成',
  failed: '评分失败',
  expired: '已过期未完成',
}

const INTERVIEW_STATUS_TAG: Record<string, 'primary' | 'warning' | 'success' | 'danger' | 'info'> = {
  ongoing: 'primary',
  scoring: 'warning',
  done: 'success',
  failed: 'danger',
  expired: 'info',
}

const GRADE_LABEL: Record<string, string> = {
  excellent: '优秀',
  good: '良好',
  pass: '合格',
  weak: '待提升',
}

const PRACTICE_MODE_LABEL: Record<string, string> = {
  normal: '普通练习',
  wrong: '错题重练',
}

// ---------------- 详情加载 ----------------
const detail = ref<StudentDetail | null>(null)
const loading = ref(false)

async function loadDetail(): Promise<void> {
  if (!studentId.value) {
    return
  }
  loading.value = true
  try {
    detail.value = await fetchStudentDetail(studentId.value)
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadDetail()
})

function goBack(): void {
  void router.push('/students')
}

function avatarText(nickname: string): string {
  return (nickname || '学').trim().slice(0, 1)
}

function statusLabel(status: string): string {
  return status === 'enabled' ? '启用' : '禁用'
}

function interviewStatusLabel(status: string): string {
  return INTERVIEW_STATUS_LABEL[status] ?? status
}

function interviewStatusTag(status: string): 'primary' | 'warning' | 'success' | 'danger' | 'info' {
  return INTERVIEW_STATUS_TAG[status] ?? 'info'
}

function gradeLabel(grade: string | null): string {
  if (!grade) {
    return '—'
  }
  return GRADE_LABEL[grade] ?? grade
}

function practiceModeLabel(mode: string): string {
  return PRACTICE_MODE_LABEL[mode] ?? mode
}

// ---------------- 启用 / 禁用 ----------------
async function handleToggleStatus(): Promise<void> {
  if (!detail.value) {
    return
  }
  const student = detail.value.basic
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
    await loadDetail()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 重置密码 ----------------
const resetDialogVisible = ref(false)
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

function openResetPassword(): void {
  resetForm.newPassword = ''
  resetDialogVisible.value = true
  resetFormRef.value?.clearValidate()
}

async function submitResetPassword(): Promise<void> {
  if (resetSubmitting.value || !detail.value) {
    return
  }
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  resetSubmitting.value = true
  try {
    await resetStudentPassword(detail.value.basic.id, resetForm.newPassword)
    ElMessage.success(`已重置学员「${detail.value.basic.nickname}」的密码，其全部登录会话已失效`)
    resetDialogVisible.value = false
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    resetSubmitting.value = false
  }
}

// ---------------- 面试报告 ----------------
const reportVisible = ref(false)
const reportLoading = ref(false)
const reportData = ref<InterviewReport | null>(null)
const reportTarget = ref<StudentInterviewItem | null>(null)

async function openReport(row: StudentInterviewItem): Promise<void> {
  reportTarget.value = row
  reportData.value = null
  reportVisible.value = true
  reportLoading.value = true
  try {
    reportData.value = await fetchStudentInterviewReport(studentId.value, row.interviewId)
  } catch {
    reportVisible.value = false
  } finally {
    reportLoading.value = false
  }
}
</script>

<template>
  <div v-loading="loading" class="admin-page">
    <div class="page-hd detail-hd">
      <div class="title-area">
        <el-button :icon="ArrowLeft" @click="goBack">返回学员列表</el-button>
        <div>
          <h1>学员详情{{ detail ? ` · ${detail.basic.nickname}` : '' }}</h1>
          <div class="sub">查看学员基本信息、学习完成记录、刷题情况与 AI 面试记录</div>
        </div>
      </div>
      <div v-if="detail" class="page-actions">
        <el-button :icon="Refresh" @click="loadDetail">刷新</el-button>
        <el-button v-perm="'student:toggle'" @click="handleToggleStatus">
          {{ detail.basic.status === 'enabled' ? '禁用账号' : '启用账号' }}
        </el-button>
        <el-button v-perm="'student:reset'" @click="openResetPassword">重置密码</el-button>
      </div>
    </div>

    <template v-if="detail">
      <!-- 基本信息 -->
      <div class="admin-card basic-card">
        <div class="basic-avatar">
          <img
            v-if="detail.basic.avatarUrl"
            :src="detail.basic.avatarUrl"
            alt="学员头像"
            referrerpolicy="no-referrer"
          />
          <span v-else>{{ avatarText(detail.basic.nickname) }}</span>
        </div>
        <div class="basic-info">
          <div class="basic-title">
            <strong class="basic-name">{{ detail.basic.nickname }}</strong>
            <el-tag
              :type="detail.basic.status === 'enabled' ? 'success' : 'danger'"
              effect="light"
              size="small"
            >
              {{ statusLabel(detail.basic.status) }}
            </el-tag>
          </div>
          <div class="basic-grid">
            <div class="info-item">
              <span class="info-label">手机号</span>
              <span class="info-value phone-value">{{ detail.basic.phone }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">注册时间</span>
              <span class="info-value">{{ formatDateTime(detail.basic.createdAt) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最近登录时间</span>
              <span class="info-value">{{ formatDateTime(detail.basic.lastLoginAt) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 学习情况 -->
      <div class="admin-card">
        <div class="section-hd">
          <h2>学习情况</h2>
          <span class="section-summary">已学完课程数：<strong>{{ detail.learning.completedCourseCount }}</strong></span>
        </div>

        <div class="subsection">
          <div class="subsection-title">路线进度</div>
          <el-table :data="detail.learning.routeProgress" row-key="routeId" empty-text="暂无上架学习路线">
            <el-table-column prop="routeName" label="学习路线" min-width="220" show-overflow-tooltip />
            <el-table-column label="已学完 / 总课程数" width="170" align="center">
              <template #default="{ row }">{{ row.completedCourseCount }} / {{ row.totalCourseCount }}</template>
            </el-table-column>
            <el-table-column label="学习进度" min-width="220">
              <template #default="{ row }">
                <el-progress :percentage="row.percent" :stroke-width="10" />
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="subsection">
          <div class="subsection-title">课程完成记录（{{ detail.learning.completions.length }}）</div>
          <el-table :data="detail.learning.completions" row-key="courseId" empty-text="暂无课程完成记录">
            <el-table-column prop="courseName" label="课程名称" min-width="280" show-overflow-tooltip />
            <el-table-column label="所属学科" min-width="200">
              <template #default="{ row }">
                <template v-if="row.subjects.length > 0">
                  <el-tag v-for="subject in row.subjects" :key="subject.id" size="small" effect="light" class="tag-gap">
                    {{ subject.name }}
                  </el-tag>
                </template>
                <span v-else class="muted-text">—</span>
              </template>
            </el-table-column>
            <el-table-column label="完成时间" width="170">
              <template #default="{ row }">
                <span class="muted-text">{{ formatDateTime(row.completedAt) }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 刷题情况 -->
      <div class="admin-card">
        <div class="section-hd">
          <h2>刷题情况</h2>
        </div>
        <div class="stat-grid">
          <div class="stat-box">
            <span class="stat-label">累计作答次数</span>
            <strong class="stat-value">{{ detail.practice.totalAnswers }}</strong>
          </div>
          <div class="stat-box">
            <span class="stat-label">答对次数</span>
            <strong class="stat-value">{{ detail.practice.correctAnswers }}</strong>
          </div>
          <div class="stat-box">
            <span class="stat-label">正确率</span>
            <strong class="stat-value">{{ formatPercent(detail.practice.correctRate) }}</strong>
          </div>
          <div class="stat-box">
            <span class="stat-label">当前错题数</span>
            <strong class="stat-value">{{ detail.practice.wrongQuestionCount }}</strong>
          </div>
        </div>

        <div class="subsection">
          <div class="subsection-title">已完成的练习记录（{{ detail.practice.finishedPractices.length }}）</div>
          <el-table :data="detail.practice.finishedPractices" row-key="practiceId" empty-text="暂无已完成的练习记录">
            <el-table-column label="练习模式" width="110" align="center">
              <template #default="{ row }">{{ practiceModeLabel(row.mode) }}</template>
            </el-table-column>
            <el-table-column label="阶段" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">
                <span :class="{ 'muted-text': !row.stageName }">{{ row.stageName || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="完成时间" width="170">
              <template #default="{ row }">
                <span class="muted-text">{{ formatDateTime(row.finishedAt) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="题数" width="80" align="center">
              <template #default="{ row }">{{ row.totalCount }}</template>
            </el-table-column>
            <el-table-column label="答对" width="80" align="center">
              <template #default="{ row }">{{ row.correctCount }}</template>
            </el-table-column>
            <el-table-column label="正确率" width="90" align="center">
              <template #default="{ row }">{{ formatPercent(row.correctRate) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 面试记录 -->
      <div class="admin-card">
        <div class="section-hd">
          <h2>AI 面试记录（{{ detail.interviews.length }}）</h2>
        </div>
        <el-table :data="detail.interviews" row-key="interviewId" empty-text="暂无面试记录">
          <el-table-column prop="subjectName" label="面试学科" min-width="160" show-overflow-tooltip />
          <el-table-column label="状态" width="130" align="center">
            <template #default="{ row }">
              <el-tag :type="interviewStatusTag(row.status)" effect="light" size="small">
                {{ interviewStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="开始时间" width="165">
            <template #default="{ row }">
              <span class="muted-text">{{ formatDateTime(row.startedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="165">
            <template #default="{ row }">
              <span class="muted-text">{{ formatDateTime(row.submittedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="完成时间" width="165">
            <template #default="{ row }">
              <span class="muted-text">{{ formatDateTime(row.finishedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="总分" width="80" align="center">
            <template #default="{ row }">{{ row.totalScore ?? '—' }}</template>
          </el-table-column>
          <el-table-column label="等级" width="90" align="center">
            <template #default="{ row }">{{ gradeLabel(row.grade) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button v-perm="'student:detail'" link type="primary" size="small" @click="openReport(row)">
                查看报告
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="学员不存在或加载失败" />

    <!-- 重置密码 -->
    <el-dialog
      v-model="resetDialogVisible"
      title="重置学员密码"
      width="480px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-alert
        :title="`即将重置学员「${detail?.basic.nickname ?? ''}」（${detail?.basic.phone ?? ''}）的登录密码，重置后其全部登录会话将立即失效。`"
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

    <!-- 面试报告 -->
    <el-dialog
      v-model="reportVisible"
      :title="`面试报告 · ${reportTarget?.subjectName ?? ''}`"
      width="820px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-loading="reportLoading" class="report-body">
        <template v-if="reportData">
          <div class="report-summary">
            <div class="report-summary-row">
              <el-tag :type="interviewStatusTag(reportData.status)" effect="light" size="small">
                {{ interviewStatusLabel(reportData.status) }}
              </el-tag>
              <template v-if="reportData.status === 'done'">
                <span class="report-score">{{ reportData.totalScore ?? '—' }} 分</span>
                <el-tag type="primary" effect="plain" size="small">{{ gradeLabel(reportData.grade) }}</el-tag>
              </template>
            </div>
            <div class="report-times">
              <span>开始：{{ formatDateTime(reportData.startedAt) }}</span>
              <span>提交：{{ formatDateTime(reportData.submittedAt) }}</span>
              <span>结束：{{ formatDateTime(reportData.finishedAt) }}</span>
            </div>
          </div>

          <el-alert
            v-if="reportData.failReason"
            :title="`评分失败原因：${reportData.failReason}`"
            type="error"
            :closable="false"
            show-icon
            class="report-alert"
          />

          <div v-if="reportData.summary" class="report-block">
            <div class="block-title">综合评语与学习建议</div>
            <div class="pre-text">{{ reportData.summary }}</div>
          </div>

          <template v-if="reportData.questions.length > 0">
            <div class="block-title">逐题明细</div>
            <div v-for="question in reportData.questions" :key="question.seq" class="report-question">
              <div class="question-hd">
                <span class="q-seq">第 {{ question.seq }} 题</span>
                <span v-if="question.score !== null" class="q-score">{{ question.score }} 分</span>
              </div>
              <div class="q-content">{{ question.content }}</div>
              <div v-if="question.images.length > 0" class="q-images">
                <img
                  v-for="url in question.images"
                  :key="url"
                  :src="url"
                  alt="题目配图"
                  referrerpolicy="no-referrer"
                />
              </div>
              <div class="qa-block">
                <div class="block-label">学员作答</div>
                <div class="pre-text">{{ question.answerText || '（未作答）' }}</div>
              </div>
              <template v-if="reportData.status === 'done'">
                <div v-if="question.comment" class="qa-block">
                  <div class="block-label">单题点评</div>
                  <div class="pre-text">{{ question.comment }}</div>
                </div>
                <div v-if="question.referencePoints" class="qa-block">
                  <div class="block-label">参考答案要点</div>
                  <div class="pre-text">{{ question.referencePoints }}</div>
                </div>
              </template>
              <div v-else class="muted-text q-pending">评分完成后展示单题得分、点评与参考答案要点</div>
            </div>
          </template>
          <el-empty v-else description="暂无题目明细" />
        </template>
      </div>
      <template #footer>
        <el-button @click="reportVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.detail-hd {
  align-items: flex-start;
}

.title-area {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}

.basic-card {
  display: flex;
  align-items: center;
  gap: 18px;
}

.basic-avatar {
  flex: none;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  overflow: hidden;
  background: linear-gradient(135deg, #4f46e5, #8b5cf6);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.basic-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.basic-info {
  flex: 1;
  min-width: 0;
}

.basic-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.basic-name {
  font-size: 18px;
  color: var(--ink);
}

.basic-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 36px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.info-label {
  color: var(--muted);
  font-size: 12px;
}

.info-value {
  color: var(--ink-2);
  font-size: 13.5px;
}

.phone-value {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.section-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.section-hd h2 {
  margin: 0;
  font-size: 16px;
  color: var(--ink);
}

.section-summary {
  color: var(--muted);
  font-size: 13px;
}

.section-summary strong {
  color: var(--primary);
  font-size: 16px;
}

.subsection + .subsection {
  margin-top: 18px;
}

.subsection-title {
  margin-bottom: 8px;
  color: var(--ink-2);
  font-size: 13px;
  font-weight: 600;
}

.tag-gap {
  margin-right: 4px;
  margin-bottom: 2px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.stat-box {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 16px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafbff;
  min-width: 0;
}

.stat-label {
  color: var(--muted);
  font-size: 12.5px;
}

.stat-value {
  color: var(--ink);
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.reset-tip {
  margin-bottom: 14px;
}

.report-body {
  min-height: 160px;
  max-height: 62vh;
  overflow-y: auto;
  padding-right: 4px;
}

.report-summary {
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafbff;
}

.report-summary-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.report-score {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary);
}

.report-times {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  margin-top: 8px;
  color: var(--muted);
  font-size: 12.5px;
}

.report-alert {
  margin-top: 12px;
}

.report-block {
  margin-top: 14px;
}

.block-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
}

.block-label {
  margin-bottom: 4px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 600;
}

.pre-text {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
  color: var(--ink-2);
  font-size: 13.5px;
}

.report-question {
  margin-top: 12px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
}

.question-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}

.q-seq {
  font-weight: 700;
  color: var(--primary);
  font-size: 13px;
}

.q-score {
  font-weight: 700;
  color: var(--primary);
}

.q-content {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
  color: var(--ink);
  font-size: 14px;
}

.q-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.q-images img {
  max-width: 220px;
  max-height: 160px;
  border-radius: 8px;
  border: 1px solid var(--line);
  object-fit: contain;
  background: #f8fafc;
}

.qa-block {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8fafc;
}

.q-pending {
  margin-top: 10px;
  font-style: italic;
}

@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
