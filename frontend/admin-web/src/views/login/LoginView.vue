<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Collection, Key, Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useSettingsStore } from '@/stores/settings'
import { ApiError } from '@/utils/request'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const settingsStore = useSettingsStore()

const DEFAULT_INTRO = '维护学科、学习路线、B 站课程与题库内容，管理学员账号，查看平台运营数据。'
/** 平台描述（在系统设置中配置）优先，未配置时使用默认介绍文案 */
const introDescription = computed(() => settingsStore.platformDescription || DEFAULT_INTRO)

/** 学员端地址（开发环境为 5173 端口，生产环境为同源根路径） */
const studentWebUrl = import.meta.env.VITE_STUDENT_WEB_URL || '/'
const studentLoginUrl = `${studentWebUrl.replace(/\/+$/, '')}/login`

const formRef = ref<FormInstance>()
const form = reactive({
  account: '',
  password: '',
})
const rules: FormRules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { max: 20, message: '账号长度不能超过 20 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { max: 50, message: '密码长度不能超过 50 个字符', trigger: 'blur' },
  ],
}

const submitting = ref(false)
const errorMessage = ref('')

/** 仅允许站内相对路径跳转，避免开放重定向 */
function resolveRedirect(): string {
  const redirect = route.query.redirect
  if (typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')) {
    return redirect
  }
  return '/dashboard'
}

async function handleSubmit(): Promise<void> {
  if (submitting.value) {
    return
  }
  errorMessage.value = ''
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await authStore.login(form.account.trim(), form.password)
    ElMessage.success('登录成功')
    await router.replace(resolveRedirect())
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-panel">
      <!-- 左侧品牌与说明区（深色渐变，与管理后台侧边栏风格一致） -->
      <section class="login-brand">
        <div class="brand-row">
          <img
            v-if="settingsStore.logoUrl"
            :src="settingsStore.logoUrl"
            alt="平台 Logo"
            class="brand-logo brand-logo-img"
          />
          <span v-else class="brand-logo">{{ settingsStore.brandInitial }}</span>
          <span class="brand-title">{{ settingsStore.platformName }}</span>
          <span class="brand-divider" />
          <span class="brand-tag">管理后台</span>
        </div>

        <div class="brand-intro">
          <h1>让教学管理<br />更清晰、更高效</h1>
          <p>{{ introDescription }}</p>
        </div>

        <ul class="feature-list">
          <li>
            <span class="feature-icon"><el-icon :size="17"><Collection /></el-icon></span>
            <div>
              <strong>内容体系</strong>
              <span>学科 → 学习路线 → 阶段 → 课程 / 题目</span>
            </div>
          </li>
          <li>
            <span class="feature-icon"><el-icon :size="17"><User /></el-icon></span>
            <div>
              <strong>学员管理</strong>
              <span>学员账号与学习、刷题、面试数据查看</span>
            </div>
          </li>
          <li>
            <span class="feature-icon"><el-icon :size="17"><Key /></el-icon></span>
            <div>
              <strong>安全可控</strong>
              <span>RBAC 角色权限 + 全程操作日志</span>
            </div>
          </li>
        </ul>

        <div class="brand-foot">{{ settingsStore.platformName }} · 管理后台</div>
      </section>

      <!-- 右侧登录表单区 -->
      <section class="login-form-pane">
        <div class="mobile-brand">
          <img
            v-if="settingsStore.logoUrl"
            :src="settingsStore.logoUrl"
            alt="平台 Logo"
            class="brand-logo brand-logo-img"
          />
          <span v-else class="brand-logo">{{ settingsStore.brandInitial }}</span>
          <span class="brand-title">{{ settingsStore.platformName }} · 管理后台</span>
        </div>

        <div class="form-head">
          <h2>欢迎回来</h2>
          <p>请使用系统用户账号登录（与学员账号相互独立）</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          hide-required-asterisk
          @submit.prevent="handleSubmit"
        >
          <el-form-item label="账号" prop="account">
            <el-input
              v-model="form.account"
              placeholder="请输入账号"
              :prefix-icon="User"
              maxlength="20"
              autocomplete="username"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              maxlength="50"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>

          <el-alert
            v-if="errorMessage"
            :title="errorMessage"
            type="error"
            :closable="false"
            show-icon
            class="login-alert"
          />

          <el-button type="primary" native-type="submit" class="login-submit" :loading="submitting">
            {{ submitting ? '登录中…' : '登 录' }}
          </el-button>
        </el-form>

        <div class="form-links">
          <a :href="studentWebUrl" class="form-link">返回学员端首页</a>
          <a :href="studentLoginUrl" class="form-link">前往学员端登录</a>
        </div>

        <div class="form-foot">© 云枢智学 · 管理后台</div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 20px;
  background:
    radial-gradient(1100px 560px at 8% 0%, #e0e7ff 0%, transparent 55%),
    radial-gradient(900px 500px at 100% 100%, #ede9fe 0%, transparent 52%),
    #f5f7fb;
}

.login-panel {
  display: flex;
  width: 100%;
  max-width: 980px;
  min-height: 600px;
  background: #fff;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 30px 80px rgba(15, 23, 42, 0.16);
}

/* ---------- 左侧品牌区 ---------- */
.login-brand {
  position: relative;
  flex: 1.08;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 28px;
  padding: 44px 40px;
  color: #fff;
  background: linear-gradient(155deg, #0f172a 0%, #1e293b 52%, #312e81 100%);
  overflow: hidden;
}

.login-brand::before,
.login-brand::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.login-brand::before {
  width: 320px;
  height: 320px;
  right: -120px;
  top: -120px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.45), transparent 70%);
}

.login-brand::after {
  width: 280px;
  height: 280px;
  left: -110px;
  bottom: -120px;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.32), transparent 70%);
}

.login-brand > * {
  position: relative;
  z-index: 1;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 800;
  box-shadow: 0 8px 20px rgba(99, 102, 241, 0.4);
  flex: none;
}

.brand-title {
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0.5px;
}

.brand-logo-img {
  object-fit: cover;
  background: #fff;
}

.brand-divider {
  width: 1px;
  height: 14px;
  background: rgba(255, 255, 255, 0.25);
}

.brand-tag {
  padding: 2px 10px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.06);
  color: #c7d2fe;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1px;
}

.brand-intro h1 {
  margin: 0 0 14px;
  font-size: 30px;
  line-height: 1.35;
  font-weight: 800;
  letter-spacing: 0.5px;
}

.brand-intro p {
  margin: 0;
  color: rgba(226, 232, 240, 0.78);
  font-size: 14px;
  line-height: 1.9;
}

.feature-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-list li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.feature-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: #c7d2fe;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.feature-list strong {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #f1f5f9;
}

.feature-list span {
  font-size: 12.5px;
  color: #94a3b8;
}

.brand-foot {
  font-size: 12px;
  color: #64748b;
  letter-spacing: 1px;
}

/* ---------- 右侧表单区 ---------- */
.login-form-pane {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 46px 44px 32px;
  background: #fff;
}

.mobile-brand {
  display: none;
  align-items: center;
  gap: 9px;
  margin-bottom: 24px;
  color: var(--ink);
}

.mobile-brand .brand-title {
  font-size: 16px;
}

.form-head h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
  color: var(--ink);
}

.form-head p {
  margin: 8px 0 26px;
  color: var(--muted);
  font-size: 13.5px;
}

.login-form-pane :deep(.el-form-item) {
  margin-bottom: 20px;
}

.login-form-pane :deep(.el-form-item__label) {
  margin-bottom: 6px;
  padding: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  line-height: 1.4;
}

.login-form-pane :deep(.el-input__wrapper) {
  height: 46px;
  padding: 1px 14px;
  border-radius: 10px;
  background: #f8fafc;
  box-shadow: 0 0 0 1px var(--line-2) inset;
  transition: all 0.15s;
}

.login-form-pane :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #a5b4fc inset;
}

.login-form-pane :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--primary) inset, 0 0 0 3px rgba(79, 70, 229, 0.12);
}

.login-form-pane :deep(.el-input__inner) {
  font-size: 14px;
  color: var(--ink);
}

.login-form-pane :deep(.el-input__prefix) {
  color: #94a3b8;
}

.login-alert {
  margin-bottom: 16px;
  border-radius: 10px;
}

.login-submit {
  width: 100%;
  height: 46px;
  margin-top: 4px;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 2px;
  box-shadow: 0 10px 22px rgba(79, 70, 229, 0.28);
}

.login-submit:hover {
  box-shadow: 0 12px 26px rgba(79, 70, 229, 0.36);
}

.form-links {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-top: 18px;
  font-size: 13px;
}

.form-link {
  color: var(--muted);
  font-weight: 500;
  transition: color 0.15s;
}

.form-link:hover {
  color: var(--primary);
  text-decoration: underline;
}

.form-foot {
  margin-top: 28px;
  text-align: center;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 860px) {
  .login-panel {
    max-width: 440px;
    min-height: auto;
  }

  .login-brand {
    display: none;
  }

  .mobile-brand {
    display: flex;
  }

  .login-form-pane {
    padding: 34px 26px 26px;
  }
}
</style>
