import type { Directive } from 'vue'
import { useAuthStore } from '@/stores/auth'

/**
 * 按钮级权限指令：v-perm="'subject:add'" 或 v-perm="['subject:add', 'subject:edit']"（满足任意一个即可）。
 * 无权限时移除元素；仅作体验优化，后端接口始终强制校验权限点。
 */
export const permissionDirective: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    const authStore = useAuthStore()
    const required = binding.value
    const allowed = Array.isArray(required)
      ? authStore.hasAnyPermission(required)
      : authStore.hasPermission(required)
    if (!allowed) {
      el.parentNode?.removeChild(el)
    }
  },
}
