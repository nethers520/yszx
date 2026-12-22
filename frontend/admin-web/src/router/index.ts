import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { AUTH_BYPASS } from '@/config/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '后台登录', public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: { path: '/dashboard' },
    children: [
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '数据看板', permission: 'dashboard:view' },
      },
      {
        path: '/content/subjects',
        name: 'SubjectList',
        component: () => import('@/views/content/SubjectListView.vue'),
        meta: { title: '学科管理', permission: 'subject:view' },
      },
      {
        path: '/content/subjects/:subjectId/stages',
        name: 'StageList',
        component: () => import('@/views/content/StageListView.vue'),
        meta: { title: '阶段管理', permission: 'stage:view' },
      },
      {
        path: '/content/routes',
        name: 'LearningRouteList',
        component: () => import('@/views/content/LearningRouteListView.vue'),
        meta: { title: '学习路线管理', permission: 'route:view' },
      },
      {
        path: '/content/courses',
        name: 'CourseList',
        component: () => import('@/views/content/CourseListView.vue'),
        meta: { title: 'B 站课程库', permission: 'course:view' },
      },
      {
        path: '/questionbank/questions',
        name: 'QuestionList',
        component: () => import('@/views/questionbank/QuestionListView.vue'),
        meta: { title: '刷题题库', permission: 'question:view' },
      },
      {
        path: '/questionbank/interview-questions',
        name: 'InterviewQuestionList',
        component: () => import('@/views/questionbank/InterviewQuestionListView.vue'),
        meta: { title: '面试题库', permission: 'interview_q:view' },
      },
      {
        path: '/students',
        name: 'StudentList',
        component: () => import('@/views/students/StudentListView.vue'),
        meta: { title: '学员管理', permission: 'student:view' },
      },
      {
        path: '/students/:studentId',
        name: 'StudentDetail',
        component: () => import('@/views/students/StudentDetailView.vue'),
        meta: { title: '学员详情', permission: 'student:detail' },
      },
      {
        path: '/system/users',
        name: 'SystemUserList',
        component: () => import('@/views/system/SystemUserListView.vue'),
        meta: { title: '系统用户管理', permission: 'user:view' },
      },
      {
        path: '/system/roles',
        name: 'RoleList',
        component: () => import('@/views/system/RoleListView.vue'),
        meta: { title: '角色管理', permission: 'role:view' },
      },
      {
        path: '/system/logs',
        name: 'OperationLogList',
        component: () => import('@/views/system/OperationLogView.vue'),
        meta: { title: '操作日志', permission: 'log:view' },
      },
      {
        path: '/system/settings',
        name: 'SystemSettings',
        component: () => import('@/views/system/SystemSettingsView.vue'),
        meta: { title: '系统设置', builtinOnly: true },
      },
      {
        path: '/403',
        name: 'Forbidden',
        component: () => import('@/views/error/ForbiddenView.vue'),
        meta: { title: '无权限' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: { path: '/dashboard' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

// 路由守卫仅负责前端导航控制；接口认证与权限校验由后端强制执行
router.beforeEach((to) => {
  const authStore = useAuthStore()
  if (to.meta.public) {
    if (authStore.isLoggedIn && to.name === 'Login') {
      return { path: '/dashboard' }
    }
    return true
  }
  // 临时预览开关（仅开发环境）：后台认证（B1）实现前允许未登录访问页面布局
  if (AUTH_BYPASS) {
    return true
  }
  if (!authStore.isLoggedIn) {
    if (authStore.token) {
      authStore.clearAuth()
    }
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.permission && !authStore.hasPermission(to.meta.permission)) {
    return { path: '/403' }
  }
  // 仅内置超级管理员可访问的页面（如系统设置）
  if (to.meta.builtinOnly && !authStore.isBuiltinAdmin) {
    return { path: '/403' }
  }
  return true
})

export default router
