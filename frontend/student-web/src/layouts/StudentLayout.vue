<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useSettingsStore } from '@/stores/settings'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const settingsStore = useSettingsStore()

const navItems = [
  { path: '/home', label: '首页' },
  { path: '/routes', label: '学习路线' },
  { path: '/practice', label: '刷题练习' },
  { path: '/wrong', label: '错题本' },
  { path: '/interview', label: 'AI 面试' },
  { path: '/records', label: '学习记录' },
]

// 详情页（如 /routes/1、/practice/2）高亮所属一级导航
const activeMenu = computed(() => {
  const current = navItems.find(
    (item) => route.path === item.path || route.path.startsWith(`${item.path}/`),
  )
  return current ? current.path : '/home'
})

const displayName = computed(() => authStore.student?.nickname || '学员')

async function handleCommand(command: string): Promise<void> {
  if (command === 'profile') {
    await router.push('/profile')
    return
  }
  if (command === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
    authStore.clearAuth()
    await router.push('/login')
  }
}
</script>

<template>
  <div class="student-shell">
    <header class="top-nav">
      <div class="top-nav-inner">
        <router-link to="/home" class="brand">
          <img
            v-if="settingsStore.logoUrl"
            :src="settingsStore.logoUrl"
            alt="平台 Logo"
            class="brand-logo brand-logo-img"
          />
          <span v-else class="brand-logo">{{ settingsStore.brandInitial }}</span>
          <span class="brand-text">{{ settingsStore.platformName }}</span>
        </router-link>
        <nav class="nav-links">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ active: activeMenu === item.path }"
          >
            {{ item.label }}
          </router-link>
        </nav>
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-entry">
            <el-avatar :size="30" :src="authStore.student?.avatarUrl || settingsStore.defaultAvatarUrl || undefined">
              {{ displayName.slice(0, 1) }}
            </el-avatar>
            <span class="user-name">{{ displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人信息</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <main class="page-container">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.student-shell {
  min-height: 100vh;
  background: var(--bg);
}

.top-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid var(--line);
  backdrop-filter: blur(8px);
}

.top-nav-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  height: 60px;
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 19px;
  font-weight: 800;
  color: var(--primary);
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.brand-logo {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #4f46e5, #8b5cf6);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  font-weight: 800;
  flex: none;
}

.brand-logo-img {
  object-fit: cover;
  background: #fff;
}

.nav-links {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 4px;
  overflow-x: auto;
}

.nav-link {
  padding: 7px 14px;
  border-radius: 9px;
  color: var(--ink-2);
  font-weight: 500;
  white-space: nowrap;
  transition: all 0.15s;
}

.nav-link:hover {
  color: var(--primary);
  background: var(--primary-50);
}

.nav-link.active {
  color: var(--primary);
  background: var(--primary-50);
  font-weight: 600;
}

.user-entry {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--ink-2);
  outline: none;
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 768px) {
  .top-nav-inner {
    gap: 12px;
    padding: 0 12px;
  }

  .user-name {
    display: none;
  }
}
</style>
