<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage, type UploadRawFile, type UploadRequestOptions } from 'element-plus'
import { Delete, Plus } from '@element-plus/icons-vue'
import { uploadAdminImage } from '@/api/file'

/** 多张图片上传（按上传顺序展示，可逐张移除）；用于题目配图、面试题配图 */
const props = withDefaults(
  defineProps<{
    modelValue: string[]
    limit?: number
    width?: number
    height?: number
    hint?: string
  }>(),
  {
    limit: 20,
    width: 96,
    height: 72,
    hint: '',
  },
)

const emit = defineEmits<{ (e: 'update:modelValue', value: string[]): void }>()

const images = computed(() => props.modelValue ?? [])
const uploading = ref(false)
const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'webp']
const MAX_SIZE = 2 * 1024 * 1024

function beforeUpload(file: UploadRawFile): boolean {
  if (images.value.length >= props.limit) {
    ElMessage.warning(`最多上传 ${props.limit} 张图片`)
    return false
  }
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
    emit('update:modelValue', [...images.value, result.url])
    ElMessage.success('图片已上传')
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

function handleRemove(index: number): void {
  const next = [...images.value]
  next.splice(index, 1)
  emit('update:modelValue', next)
}
</script>

<template>
  <div class="multi-image-uploader">
    <div class="image-list">
      <div
        v-for="(url, index) in images"
        :key="`${url}-${index}`"
        class="preview"
        :style="{ width: `${props.width}px`, height: `${props.height}px` }"
      >
        <img :src="url" alt="已上传图片" />
        <button type="button" class="remove-btn" title="移除图片" @click="handleRemove(index)">
          <el-icon><Delete /></el-icon>
        </button>
      </div>
      <el-upload
        v-if="images.length < props.limit"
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
          <span>添加图片</span>
        </div>
      </el-upload>
    </div>
    <div class="form-hint">{{ props.hint || `支持 jpg / jpeg / png / webp，单张不超过 2MB，最多 ${props.limit} 张` }}</div>
  </div>
</template>

<style scoped>
.multi-image-uploader {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  width: 100%;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preview {
  position: relative;
  border: 1px solid var(--line);
  border-radius: 8px;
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
  top: 3px;
  right: 3px;
  width: 20px;
  height: 20px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 50%;
  background: rgba(15, 23, 42, 0.65);
  color: #fff;
  cursor: pointer;
  font-size: 11px;
}

.remove-btn:hover {
  background: rgba(185, 28, 28, 0.9);
}

.upload-trigger {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  border: 1px dashed var(--line-2);
  border-radius: 8px;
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
</style>
