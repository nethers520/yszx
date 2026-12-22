<script setup lang="ts">
import { onMounted, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { useSettingsStore } from '@/stores/settings'

const route = useRoute()
const settingsStore = useSettingsStore()

onMounted(() => {
  void settingsStore.loadPublicSettings()
})

// 浏览器标题：{页面标题} - {平台名称}
watchEffect(() => {
  document.title = route.meta.title
    ? `${route.meta.title} - ${settingsStore.platformName}`
    : settingsStore.platformName
})
</script>

<template>
  <router-view />
</template>
