<script setup lang="ts">
/** 页面占位组件：基础工程阶段用于标识各页面路由，后续由各业务页面替换 */
defineProps<{
  title: string
  description?: string
}>()
</script>

<template>
  <div class="page-placeholder">
    <el-card shadow="never" class="placeholder-card">
      <div class="placeholder-head">
        <h2>{{ title }}</h2>
        <p v-if="description" class="placeholder-desc">{{ description }}</p>
      </div>
      <el-empty description="页面功能开发中，敬请期待" />
    </el-card>
  </div>
</template>

<style scoped>
.placeholder-card {
  border: 1px solid var(--line);
  border-radius: var(--radius);
}

.placeholder-head h2 {
  font-size: 18px;
  color: var(--ink);
}

.placeholder-desc {
  margin: 6px 0 0;
  color: var(--muted);
  font-size: 13px;
}
</style>
