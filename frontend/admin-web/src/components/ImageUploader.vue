<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, type UploadRawFile, type UploadRequestOptions } from 'element-plus'
import { Delete, Plus } from '@element-plus/icons-vue'
import { uploadAdminImage } from '@/api/file'

/** 单张图片上传（调用 A06 上传接口，返回 /uploads/** 地址）；用于路线封面、课程封面等 */
const props = withDefaults(
  defineProps<{
    modelValue: string | null
    width?: number
    height?: number
    hint?: string
  }>(),
  {
    width: 160,
    height: 100,
    hint: '支持 jpg / jpeg / png / webp，单张不超过 2MB',
  },
)

const emit = defineEmits<{ (e: 'update:modelValue', value: string | null): void }>()

const uploadTriggerVisible = ref(true)
const uploading = ref(false)
const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'webp']
const MAX_SIZE = 2 * 1024 * 1024

function beforeUpload(file: UploadRawFile): boolean {
  const ext = file.name.split('.').pop()?.toLowerCase() ?? ''
  if (!ALLOWED_EXTENSIONS.includes(ext)) {
    ElMessage.error('仅支持 jpg / jpeg / png / webp 格式的图片')
    return false
  }
  if (file.size > MAX_SIZE) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

async function handleUpload(options: UploadRequestOptions): Promise<void> {
  if (uploading.value) {
    return
  }
  uploading.value = true
  try {
    const result = await uploadAdminImage(options.file)
    emit('update:modelValue', result.url)
    ElMessage.success('图片已上传')
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

function handleRemove(): void {
  uploadTriggerVisible.value = true
  emit('update:modelValue', null)
}
</script>

<template>
  <div class="image-uploader">
    <div v-if="props.modelValue" class="preview" :style="{ width: `${props.width}px`, height: `${props.height}px` }">
      <img :src="props.modelValue" alt="已上传图片" />
      <button type="button" class="remove-btn" title="移除图片" @click="handleRemove">
        <el-icon><Delete /></el-icon>
      </button>
    </div>
    <el-upload
      v-else-if="uploadTriggerVisible"
      :show-file-list="false"
      :http-request="handleUpload"
      :before-upload="beforeUpload"
      accept=".jpg,.jpeg,.png,.webp"
    >
      <div
        v-loading="uploading"
        class="upload-trigger"
        :style="{ width: `${props.width}px`, height: `${props.height}px` }"
      >
        <el-icon><Plus /></el-icon>
        <span>上传图片</span>
      </div>
    </el-upload>
    <div class="form-hint">{{ props.hint }}</div>
  </div>
</template>

<style scoped>
.image-uploader {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.preview {
  position: relative;
  border: 1px solid var(--line);
  border-radius: 10px;
  overflow: hidden;
  background: var(--bg);
}

.preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.remove-btn {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 24px;
  height: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 50%;
  background: rgba(15, 23, 42, 0.65);
  color: #fff;
  cursor: pointer;
  font-size: 13px;
}

.remove-btn:hover {
  background: rgba(185, 28, 28, 0.9);
}

.upload-trigger {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border: 1px dashed var(--line-2);
  border-radius: 10px;
  background: #f8fafc;
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s;
}

.upload-trigger:hover {
  border-color: var(--primary);
  color: var(--primary);
}

.upload-trigger .el-icon {
  font-size: 18px;
}
</style>
