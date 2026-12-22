<script setup lang="ts">
import PagePlaceholder from '@/components/PagePlaceholder.vue'
import { useSettingsStore } from '@/stores/settings'

const settingsStore = useSettingsStore()
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <img
          v-if="settingsStore.logoUrl"
          :src="settingsStore.logoUrl"
          alt="平台 Logo"
          class="auth-logo auth-logo-img"
        />
        <span v-else class="auth-logo">{{ settingsStore.brandInitial }}</span>
        <span>{{ settingsStore.platformName }}</span>
      </div>
      <p v-if="settingsStore.platformDescription" class="auth-desc">{{ settingsStore.platformDescription }}</p>
      <PagePlaceholder title="学员注册" description="手机号 + 密码注册，注册成功即登录（接口 S01），开发中" />
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background: linear-gradient(135deg, #eef2ff 0%, #f5f7fb 45%, #eff6ff 100%);
}

.auth-card {
  width: 100%;
  max-width: 440px;
}

.auth-brand {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  font-size: 24px;
  font-weight: 800;
  color: var(--primary);
  margin-bottom: 8px;
}

.auth-logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #4f46e5, #8b5cf6);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  font-weight: 800;
  flex: none;
}

.auth-logo-img {
  object-fit: cover;
  background: #fff;
}

.auth-desc {
  margin: 0 0 14px;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
}
</style>
