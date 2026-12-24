<script setup lang="ts">
import { computed } from 'vue'
import type { BatchDeleteResult } from '@/types/api'

const props = defineProps<{
  modelValue: boolean
  result: BatchDeleteResult | null
  title?: string
}>()

const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="title || '批量删除结果'"
    width="640px"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <template v-if="result">
      <div class="result-summary">
        <span class="success-text">成功删除 {{ result.deletedCount }} 条</span>
        <template v-if="result.skipped.length > 0">
          ，<span class="fail-text">跳过 {{ result.skipped.length }} 条</span>
        </template>
      </div>
      <el-table v-if="result.skipped.length > 0" :data="result.skipped" max-height="320" border>
        <el-table-column label="名称" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.name || `ID ${row.id}` }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="跳过原因" min-width="240" show-overflow-tooltip />
      </el-table>
    </template>
    <template #footer>
      <el-button type="primary" @click="visible = false">知道了</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.result-summary {
  margin-bottom: 12px;
  font-size: 14px;
  color: var(--ink-2);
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
