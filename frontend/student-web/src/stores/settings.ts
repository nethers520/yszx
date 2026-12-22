import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchPublicSettings, type PlatformSettings } from '@/api/settings'

export const DEFAULT_PLATFORM_NAME = '云枢智学'

/**
 * 平台基础设置（全局品牌信息）：应用启动时通过公共接口读取，
 * 用于学员端导航品牌、登录 / 注册页品牌、浏览器标题与默认头像。
 */
export const useSettingsStore = defineStore('settings', () => {
  const platformName = ref(DEFAULT_PLATFORM_NAME)
  const platformDescription = ref('')
  const logoUrl = ref<string | null>(null)
  const defaultAvatarUrl = ref<string | null>(null)
  const loaded = ref(false)

  /** 无 Logo 图片时的默认图标文字（取平台名称首字） */
  const brandInitial = computed(() => platformName.value.trim().slice(0, 1) || '云')

  function apply(settings: Partial<PlatformSettings>): void {
    const name = (settings.platformName ?? '').trim()
    platformName.value = name || DEFAULT_PLATFORM_NAME
    platformDescription.value = settings.platformDescription ?? ''
    logoUrl.value = settings.logoUrl ?? null
    defaultAvatarUrl.value = settings.defaultAvatarUrl ?? null
  }

  async function loadPublicSettings(): Promise<void> {
    try {
      apply(await fetchPublicSettings())
    } catch {
      // 公共设置读取失败时使用默认品牌信息，不阻塞页面
    } finally {
      loaded.value = true
    }
  }

  return {
    platformName,
    platformDescription,
    logoUrl,
    defaultAvatarUrl,
    loaded,
    brandInitial,
    apply,
    loadPublicSettings,
  }
})
