<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome(): void {
  void router.push('/dashboard')
}
</script>

<template>
  <div class="admin-card forbidden-card">
    <el-result icon="warning" title="403" sub-title="没有访问该功能的权限">
      <template #extra>
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.forbidden-card {
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
