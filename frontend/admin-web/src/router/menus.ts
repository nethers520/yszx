import type { Component } from 'vue'
import {
  Avatar,
  ChatLineSquare,
  Collection,
  DataAnalysis,
  Document,
  EditPen,
  Lock,
  Reading,
  Setting,
  User,
  VideoPlay,
} from '@element-plus/icons-vue'

/** 侧边菜单项：permission 为访问该页面所需权限点（与 permissions.code 一致） */
export interface AdminMenuItem {
  path: string
  title: string
  icon: Component
  permission: string
  /** 为 true 时仅内置超级管理员可见与可访问（如系统设置） */
  builtinOnly?: boolean
}

/** 侧边菜单分组（分组标题展示在菜单上方，可折叠） */
export interface AdminMenuGroup {
  key: string
  title: string
  items: AdminMenuItem[]
}

/** 管理后台菜单分组（权限点见 docs/需求文档-PRD.md 附录 A） */
export const adminMenuGroups: AdminMenuGroup[] = [
  {
    key: 'overview',
    title: '概览',
    items: [{ path: '/dashboard', title: '数据看板', icon: DataAnalysis, permission: 'dashboard:view' }],
  },
  {
    key: 'content',
    title: '内容管理',
    items: [
      { path: '/content/subjects', title: '学科管理', icon: Collection, permission: 'subject:view' },
      { path: '/content/courses', title: 'B 站课程库', icon: VideoPlay, permission: 'course:view' },
      { path: '/questionbank/questions', title: '刷题题库', icon: EditPen, permission: 'question:view' },
      {
        path: '/questionbank/interview-questions',
        title: '面试题库',
        icon: ChatLineSquare,
        permission: 'interview_q:view',
      },
      { path: '/content/routes', title: '学习路线', icon: Reading, permission: 'route:view' },
    ],
  },
  {
    key: 'student',
    title: '学员管理',
    items: [{ path: '/students', title: '学员管理', icon: User, permission: 'student:view' }],
  },
  {
    key: 'system',
    title: '系统管理',
    items: [
      { path: '/system/users', title: '系统用户', icon: Avatar, permission: 'user:view' },
      { path: '/system/roles', title: '角色管理', icon: Lock, permission: 'role:view' },
      { path: '/system/logs', title: '操作日志', icon: Document, permission: 'log:view' },
      {
        path: '/system/settings',
        title: '系统设置',
        icon: Setting,
        permission: '',
        builtinOnly: true,
      },
    ],
  },
]

/** 扁平化的全部菜单项（用于路由高亮匹配） */
export const adminMenus: AdminMenuItem[] = adminMenuGroups.flatMap((group) => group.items)
