import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/RegisterView.vue'),
    meta: { title: '注册', public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/StudentLayout.vue'),
    redirect: { name: 'Home' },
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/home/HomeView.vue'),
        meta: { title: '首页' },
      },
      {
        path: 'routes',
        name: 'RouteList',
        component: () => import('@/views/routes/RouteListView.vue'),
        meta: { title: '学习路线' },
      },
      {
        path: 'routes/:routeId',
        name: 'RouteDetail',
        component: () => import('@/views/routes/RouteDetailView.vue'),
        meta: { title: '学习路线详情' },
      },
      {
        path: 'practice',
        name: 'PracticeSelection',
        component: () => import('@/views/practice/PracticeSelectionView.vue'),
        meta: { title: '刷题练习' },
      },
      {
        path: 'practice/:stageId',
        name: 'PracticeSession',
        component: () => import('@/views/practice/PracticeSessionView.vue'),
        meta: { title: '练习作答' },
      },
      {
        path: 'practice/:practiceId/summary',
        name: 'PracticeSummary',
        component: () => import('@/views/practice/PracticeSummaryView.vue'),
        meta: { title: '练习小结' },
      },
      {
        path: 'wrong',
        name: 'WrongQuestions',
        component: () => import('@/views/wrong/WrongQuestionsView.vue'),
        meta: { title: '错题本' },
      },
      {
        path: 'interview',
        name: 'InterviewSelection',
        component: () => import('@/views/interview/InterviewSelectionView.vue'),
        meta: { title: 'AI 面试' },
      },
      {
        path: 'interview/session/:interviewId',
        name: 'InterviewSession',
        component: () => import('@/views/interview/InterviewSessionView.vue'),
        meta: { title: '面试作答' },
      },
      {
        path: 'interview/report/:interviewId',
        name: 'InterviewReport',
        component: () => import('@/views/interview/InterviewReportView.vue'),
        meta: { title: '面试报告' },
      },
      {
        path: 'interviews',
        name: 'InterviewRecords',
        component: () => import('@/views/interview/InterviewRecordsView.vue'),
        meta: { title: '面试记录' },
      },
      {
        path: 'records',
        name: 'LearningRecords',
        component: () => import('@/views/records/LearningRecordsView.vue'),
        meta: { title: '学习记录' },
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/ProfileView.vue'),
        meta: { title: '个人信息' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: { name: 'Home' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const authStore = useAuthStore()
  if (to.meta.public) {
    // 已登录用户访问登录 / 注册页时回到首页
    if (authStore.isLoggedIn && (to.name === 'Login' || to.name === 'Register')) {
      return { name: 'Home' }
    }
    return true
  }
  if (!authStore.isLoggedIn) {
    if (authStore.token) {
      authStore.clearAuth()
    }
    return { name: 'Login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
