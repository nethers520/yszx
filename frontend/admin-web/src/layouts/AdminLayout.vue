<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElCollapseTransition, ElMessageBox } from 'element-plus'
import { ArrowDown, House, SwitchButton } from '@element-plus/icons-vue'
import { adminMenuGroups, adminMenus } from '@/router/menus'
import { useAuthStore } from '@/stores/auth'
import { useSettingsStore } from '@/stores/settings'
import { AUTH_BYPASS } from '@/config/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const settingsStore = useSettingsStore()

/** 学员端地址（开发环境为 5173 端口，生产环境为同源根路径） */
const studentWebUrl = import.meta.env.VITE_STUDENT_WEB_URL || '/'

// 仅展示当前用户有权限访问的菜单（系统设置仅内置超管可见）；分组内无可见菜单时整个分组不展示
const visibleGroups = computed(() =>
  adminMenuGroups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) =>
        item.builtinOnly ? authStore.isBuiltinAdmin : authStore.hasPermission(item.permission),
      ),
    }))
    .filter((group) => group.items.length > 0),
)

// 详情页（如 /students/1、/content/subjects/1/stages）高亮所属一级菜单
const activeMenu = computed(() => {
  const matched = adminMenus
    .filter((item) => route.path === item.path || route.path.startsWith(`${item.path}/`))
    .sort((a, b) => b.path.length - a.path.length)[0]
  return matched ? matched.path : route.path
})

// 分组折叠状态：默认全部展开，点击分组标题切换
const collapsedGroups = reactive<Record<string, boolean>>({})

function toggleGroup(key: string): void {
  collapsedGroups[key] = !collapsedGroups[key]
}

function isGroupCollapsed(key: string): boolean {
  return !!collapsedGroups[key]
}

// 路由切换后自动展开当前页面所在分组，避免页面被折叠在菜单外
watch(
  () => activeMenu.value,
  (menuPath) => {
    const group = adminMenuGroups.find((item) => item.items.some((menu) => menu.path === menuPath))
    if (group) {
      collapsedGroups[group.key] = false
    }
  },
)

const pageTitle = computed(() => route.meta.title ?? '')

const displayName = computed(
  () => authStore.user?.name || authStore.user?.account || (AUTH_BYPASS ? '预览用户' : '管理员'),
)

/** 顶栏头像文字：系统管理员显示「管」，其他用户取姓名首字 */
const avatarText = computed(() => {
  const name = displayName.value.trim()
  if (!name || name.startsWith('系统管理员')) {
    return '管'
  }
  return name.slice(0, 1)
})

/** 角色名称列表（多个角色以胶囊标签展示） */
const displayRoles = computed<string[]>(() => {
  const names = (authStore.user?.roles ?? []).map((role) => role.name).filter(Boolean)
  if (names.length > 0) {
    return names
  }
  return AUTH_BYPASS ? ['布局预览'] : ['未分配角色']
})

/** 顶栏「退出」下拉菜单：返回前台（当前页直接跳转学员端）/ 退出登录（二次确认） */
async function handleUserCommand(command: string): Promise<void> {
  if (command === 'front') {
    window.location.href = studentWebUrl
    return
  }
  if (command === 'logout') {
    await handleLogout()
  }
}

async function handleLogout(): Promise<void> {
  await ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning',
  })
  // 调用 A02 撤销服务端会话并清理本地登录态，再回到登录页
  await authStore.logout()
  await router.push('/login')
}
</script>

<template>
  <div class="admin-layout">
    <aside class="admin-side">
      <router-link to="/dashboard" class="side-brand">
        <img
          v-if="settingsStore.logoUrl"
          :src="settingsStore.logoUrl"
          alt="平台 Logo"
          class="brand-logo brand-logo-img"
        />
        <span v-else class="brand-logo">{{ settingsStore.brandInitial }}</span>
        <span class="brand-name">{{ settingsStore.platformName }}<small>管理后台</small></span>
      </router-link>

      <nav class="side-menu">
        <div v-for="group in visibleGroups" :key="group.key" class="menu-group">
          <button
            type="button"
            class="menu-group-title"
            :aria-expanded="!isGroupCollapsed(group.key)"
            @click="toggleGroup(group.key)"
          >
            <span>{{ group.title }}</span>
            <el-icon class="group-arrow" :class="{ collapsed: isGroupCollapsed(group.key) }">
              <ArrowDown />
            </el-icon>
          </button>
          <ElCollapseTransition>
            <div v-show="!isGroupCollapsed(group.key)" class="menu-group-items">
              <router-link
                v-for="item in group.items"
                :key="item.path"
                :to="item.path"
                class="menu-item"
                :class="{ active: activeMenu === item.path }"
              >
                <el-icon :size="17"><component :is="item.icon" /></el-icon>
                <span>{{ item.title }}</span>
              </router-link>
            </div>
          </ElCollapseTransition>
        </div>
      </nav>

      <div class="side-footer">
        <a class="side-link" :href="studentWebUrl" target="_blank" rel="noopener">
          <el-icon :size="14"><House /></el-icon>
          <span>打开学员端</span>
        </a>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <div class="topbar-title">{{ pageTitle }}</div>
        <div class="topbar-user">
          <div class="user-chip">
            <span class="user-avatar">{{ avatarText }}</span>
            <div class="user-text">
              <span class="user-name" :title="displayName">{{ displayName }}</span>
              <span class="user-roles">
                <span v-for="role in displayRoles" :key="role" class="role-badge">{{ role }}</span>
              </span>
            </div>
          </div>

          <el-dropdown trigger="click" placement="bottom-end" @command="handleUserCommand">
            <button type="button" class="logout-trigger">
              <el-icon :size="15"><SwitchButton /></el-icon>
              <span>退出</span>
              <el-icon :size="12" class="trigger-arrow"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="front">
                  <el-icon><House /></el-icon>
                  返回前台
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
}

/* ---------- 侧边栏（对齐原型 .a-side） ---------- */
.admin-side {
  width: 226px;
  flex: none;
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0f172a, #111827);
  color: #cbd5e1;
}

.side-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 18px 18px 12px;
  color: #fff;
  font-size: 17px;
  font-weight: 800;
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

.brand-name {
  line-height: 1.2;
}

.brand-name small {
  display: block;
  font-size: 11px;
  font-weight: 500;
  color: #94a3b8;
  letter-spacing: 1.5px;
}

.side-menu {
  flex: 1;
  padding: 8px 10px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

/* ---------- 菜单分组（可折叠） ---------- */
.menu-group + .menu-group {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.menu-group-title {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 6px 12px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #7c8aa0;
  font-family: inherit;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.5px;
  cursor: pointer;
  transition: color 0.15s, background 0.15s;
}

.menu-group-title:hover {
  color: #cbd5e1;
  background: rgba(255, 255, 255, 0.04);
}

.group-arrow {
  font-size: 12px;
  transition: transform 0.2s;
}

.group-arrow.collapsed {
  transform: rotate(-90deg);
}

.menu-group-items {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-top: 2px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 9px;
  color: #cbd5e1;
  font-size: 14px;
  transition: all 0.15s;
}

.menu-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

.menu-item.active {
  background: linear-gradient(90deg, rgba(99, 102, 241, 0.42), rgba(139, 92, 246, 0.16));
  color: #fff;
  font-weight: 600;
}

.side-footer {
  padding: 12px 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.side-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 8px;
  border-radius: 8px;
  font-size: 12.5px;
  color: #94a3b8;
  transition: all 0.15s;
}

.side-link:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

/* ---------- 主区域（对齐原型 .a-main / .a-topbar / .a-content） ---------- */
.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-topbar {
  position: sticky;
  top: 0;
  z-index: 40;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.topbar-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-user {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  flex: none;
}

/* ---------- 用户信息（头像 + 姓名 + 角色胶囊） ---------- */
.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 3px 4px;
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #4f46e5, #8b5cf6);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(79, 70, 229, 0.28);
  flex: none;
}

.user-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.25;
  min-width: 0;
}

.user-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink);
  white-space: nowrap;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-roles {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.role-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--primary-50);
  color: var(--primary);
  font-size: 11.5px;
  font-weight: 600;
  line-height: 1.6;
  white-space: nowrap;
}

/* ---------- 退出下拉按钮 ---------- */
.logout-trigger {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 9px;
  background: #fff;
  color: var(--ink-2);
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.15s;
}

.logout-trigger:hover {
  border-color: #c7d2fe;
  background: var(--primary-50);
  color: var(--primary);
}

.trigger-arrow {
  color: #94a3b8;
  transition: color 0.15s;
}

.logout-trigger:hover .trigger-arrow {
  color: var(--primary);
}

.admin-content {
  flex: 1;
  min-width: 0;
  padding: 22px 24px 44px;
  background: var(--bg);
}

/* ---------- 响应式（对齐原型断点） ---------- */
@media (max-width: 768px) {
  .admin-side {
    width: 64px;
  }

  .side-brand {
    justify-content: center;
    padding: 18px 0 12px;
  }

  .brand-name,
  .menu-item span,
  .side-link span,
  .user-text {
    display: none;
  }

  .topbar-user {
    gap: 8px;
  }

  .menu-group-title {
    justify-content: center;
    padding: 6px 0;
  }

  .menu-group-title span,
  .group-arrow {
    display: none;
  }

  .menu-group + .menu-group {
    margin-top: 6px;
    padding-top: 6px;
  }

  .menu-item {
    justify-content: center;
    padding: 9px 0;
  }

  .side-footer {
    padding: 12px 8px;
    align-items: center;
  }

  .admin-topbar {
    padding: 0 12px;
  }
}

@media (max-width: 640px) {
  .admin-content {
    padding: 14px 12px 30px;
  }
}
</style>
