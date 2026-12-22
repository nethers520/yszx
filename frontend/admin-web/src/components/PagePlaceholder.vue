<script setup lang="ts">
/** 页面空态组件：本次仅实现页面布局骨架（页头 + 内容卡片空态），业务内容后续开发时替换 */
defineProps<{
  title: string
  description?: string
}>()
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>{{ title }}</h1>
        <div v-if="description" class="sub">{{ description }}</div>
      </div>
    </div>
    <div class="admin-card empty-card">
      <el-empty description="页面内容开发中，敬请期待" :image-size="96" />
    </div>
  </div>
</template>

<style scoped>
.empty-card {
  padding: 28px 20px;
}
</style>
