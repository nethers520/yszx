<script setup lang="ts">
import { onMounted, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { useSettingsStore } from '@/stores/settings'

const route = useRoute()
const settingsStore = useSettingsStore()

onMounted(() => {
  void settingsStore.loadPublicSettings()
})

// 浏览器标题：{页面标题} - {平台名称}管理后台
watchEffect(() => {
  const platformName = settingsStore.platformName
  document.title = route.meta.title
    ? `${route.meta.title} - ${platformName}管理后台`
    : `${platformName} · 管理后台`
})
</script>

<template>
  <router-view />
</template>
