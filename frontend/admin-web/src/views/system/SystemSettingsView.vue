<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { fetchAdminSettings, updateAdminSettings, type PlatformSettings } from '@/api/settings'
import { uploadAdminImage } from '@/api/file'
import { useSettingsStore } from '@/stores/settings'

interface SettingsForm {
  platformName: string
  platformDescription: string
  logoUrl: string
  defaultAvatarUrl: string
}

const ALLOWED_MIME_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const ALLOWED_EXTENSION = /\.(jpe?g|png|webp)$/i
const MAX_IMAGE_SIZE = 2 * 1024 * 1024

const settingsStore = useSettingsStore()

const loading = ref(false)
const saving = ref(false)
const uploadingField = ref<'logo' | 'avatar' | null>(null)
const formRef = ref<FormInstance>()
const logoInputRef = ref<HTMLInputElement>()
const avatarInputRef = ref<HTMLInputElement>()

const form = reactive<SettingsForm>({
  platformName: '云枢智学',
  platformDescription: '',
  logoUrl: '',
  defaultAvatarUrl: '',
})
/** 上次已保存的值，供「重置」按钮恢复 */
const savedSnapshot = ref<SettingsForm | null>(null)

const rules: FormRules = {
  platformName: [
    { required: true, message: '请输入平台名称', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (typeof value === 'string' && value.length > 0 && !value.trim()) {
          callback(new Error('请输入平台名称'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
    { max: 50, message: '平台名称长度不能超过 50 个字符', trigger: 'blur' },
  ],
  platformDescription: [{ max: 255, message: '平台描述长度不能超过 255 个字符', trigger: 'blur' }],
}

function applyToForm(settings: PlatformSettings): void {
  form.platformName = settings.platformName || '云枢智学'
  form.platformDescription = settings.platformDescription ?? ''
  form.logoUrl = settings.logoUrl ?? ''
  form.defaultAvatarUrl = settings.defaultAvatarUrl ?? ''
}

function snapshot(): SettingsForm {
  return {
    platformName: form.platformName,
    platformDescription: form.platformDescription,
    logoUrl: form.logoUrl,
    defaultAvatarUrl: form.defaultAvatarUrl,
  }
}

async function loadSettings(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchAdminSettings()
    applyToForm(data)
    savedSnapshot.value = snapshot()
    settingsStore.apply(data)
  } catch {
    ElMessage.error('加载系统设置失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadSettings()
})

// ---------------- 图片上传（A06，jpg/jpeg/png/webp，≤ 2MB） ----------------
function triggerSelect(field: 'logo' | 'avatar'): void {
  if (uploadingField.value) {
    return
  }
  if (field === 'logo') {
    logoInputRef.value?.click()
  } else {
    avatarInputRef.value?.click()
  }
}

async function handleFileChange(event: Event, field: 'logo' | 'avatar'): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  // 清空 input，保证再次选择同一文件也能触发 change
  input.value = ''
  if (!file) {
    return
  }
  if (!ALLOWED_EXTENSION.test(file.name) || (file.type && !ALLOWED_MIME_TYPES.includes(file.type))) {
    ElMessage.error('仅支持 jpg / jpeg / png / webp 格式的图片')
    return
  }
  if (file.size > MAX_IMAGE_SIZE) {
    ElMessage.error('图片大小不能超过 2MB')
    return
  }
  uploadingField.value = field
  try {
    const { url } = await uploadAdminImage(file)
    if (field === 'logo') {
      form.logoUrl = url
    } else {
      form.defaultAvatarUrl = url
    }
    ElMessage.success('图片已上传，保存设置后生效')
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    uploadingField.value = null
  }
}

function removeImage(field: 'logo' | 'avatar'): void {
  if (uploadingField.value) {
    return
  }
  if (field === 'logo') {
    form.logoUrl = ''
  } else {
    form.defaultAvatarUrl = ''
  }
}

// ---------------- 保存 / 重置 ----------------
async function handleSave(): Promise<void> {
  if (saving.value) {
    return
  }
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const saved = await updateAdminSettings({
      platformName: form.platformName.trim(),
      platformDescription: form.platformDescription.trim() || null,
      logoUrl: form.logoUrl || null,
      defaultAvatarUrl: form.defaultAvatarUrl || null,
    })
    applyToForm(saved)
    savedSnapshot.value = snapshot()
    // 立即应用到全局品牌（侧边栏、登录页、浏览器标题）
    settingsStore.apply(saved)
    ElMessage.success('设置已保存')
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    saving.value = false
  }
}

function handleReset(): void {
  if (!savedSnapshot.value) {
    return
  }
  Object.assign(form, savedSnapshot.value)
  formRef.value?.clearValidate()
}
</script>

<template>
  <div class="admin-page">
    <div v-loading="loading" class="admin-card settings-card">
      <div class="settings-head">
        <h2>基本信息设置</h2>
        <p>配置平台的基本信息与展示内容</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="settings-form">
        <el-form-item label="平台名称" prop="platformName">
          <el-input v-model="form.platformName" placeholder="请输入平台名称" maxlength="50" />
          <div class="form-hint">显示在浏览器标题和页面 Logo 旁的名称</div>
        </el-form-item>

        <el-form-item label="平台描述" prop="platformDescription">
          <el-input
            v-model="form.platformDescription"
            type="textarea"
            :rows="4"
            placeholder="请输入平台描述"
            maxlength="255"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="Logo">
          <div class="upload-row">
            <div class="upload-box logo-box" title="上传 Logo" @click="triggerSelect('logo')">
              <img v-if="form.logoUrl" :src="form.logoUrl" alt="平台 Logo" />
              <el-icon v-else :size="22"><Plus /></el-icon>
              <div v-if="uploadingField === 'logo'" class="upload-mask">上传中…</div>
            </div>
            <div class="upload-info">
              <div class="upload-actions">
                <button
                  type="button"
                  class="upload-link"
                  :disabled="uploadingField !== null"
                  @click="triggerSelect('logo')"
                >
                  {{ form.logoUrl ? '更换图片' : '上传图片' }}
                </button>
                <button v-if="form.logoUrl" type="button" class="upload-remove" @click="removeImage('logo')">
                  移除
                </button>
              </div>
              <div class="form-hint">建议尺寸 256x256px，支持 JPG / JPEG / PNG / WEBP，大小不超过 2MB</div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="默认头像">
          <div class="upload-row">
            <div class="upload-box avatar-box" title="上传默认头像" @click="triggerSelect('avatar')">
              <img v-if="form.defaultAvatarUrl" :src="form.defaultAvatarUrl" alt="默认头像" />
              <el-icon v-else :size="22"><Plus /></el-icon>
              <div v-if="uploadingField === 'avatar'" class="upload-mask">上传中…</div>
            </div>
            <div class="upload-info">
              <div class="upload-actions">
                <button
                  type="button"
                  class="upload-link"
                  :disabled="uploadingField !== null"
                  @click="triggerSelect('avatar')"
                >
                  {{ form.defaultAvatarUrl ? '更换图片' : '上传图片' }}
                </button>
                <button
                  v-if="form.defaultAvatarUrl"
                  type="button"
                  class="upload-remove"
                  @click="removeImage('avatar')"
                >
                  移除
                </button>
              </div>
              <div class="form-hint">
                用户未设置头像时显示，支持 JPG / JPEG / PNG / WEBP，大小不超过 2MB
              </div>
            </div>
          </div>
        </el-form-item>

        <input
          ref="logoInputRef"
          type="file"
          class="hidden-input"
          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          @change="handleFileChange($event, 'logo')"
        />
        <input
          ref="avatarInputRef"
          type="file"
          class="hidden-input"
          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          @change="handleFileChange($event, 'avatar')"
        />
      </el-form>

      <div class="settings-footer">
        <el-button :disabled="saving" @click="handleReset">重置</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存设置</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.settings-card {
  padding: 26px 28px 22px;
}

.settings-head h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
}

.settings-head p {
  margin: 6px 0 22px;
  color: var(--muted);
  font-size: 13px;
}

.settings-form {
  max-width: 660px;
}

.settings-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.settings-form :deep(.el-form-item__label) {
  margin-bottom: 6px;
  padding: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-2);
  line-height: 1.4;
}

.settings-form :deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 9px;
}

.settings-form :deep(.el-textarea__inner) {
  border-radius: 9px;
  padding: 10px 12px;
}

/* ---------- 图片上传 ---------- */
.upload-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.upload-box {
  position: relative;
  width: 96px;
  height: 96px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed var(--line-2);
  border-radius: 12px;
  background: #f8fafc;
  color: #94a3b8;
  cursor: pointer;
  overflow: hidden;
  transition: all 0.15s;
}

.upload-box:hover {
  border-color: var(--primary);
  background: var(--primary-50);
  color: var(--primary);
}

.upload-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.avatar-box {
  border-radius: 50%;
}

.upload-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.55);
  color: #fff;
  font-size: 12.5px;
  font-weight: 600;
}

.upload-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 6px;
  min-width: 0;
}

.upload-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.upload-link {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--primary);
  font-family: inherit;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: color 0.15s;
}

.upload-link:hover {
  color: var(--primary-600);
  text-decoration: underline;
}

.upload-link:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  text-decoration: none;
}

.upload-remove {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--muted);
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.15s;
}

.upload-remove:hover {
  color: var(--red);
}

.hidden-input {
  display: none;
}

.settings-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 6px;
  padding-top: 18px;
  border-top: 1px solid var(--line);
}

@media (max-width: 640px) {
  .settings-card {
    padding: 18px 14px 16px;
  }
}
</style>
