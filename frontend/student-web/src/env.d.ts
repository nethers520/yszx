/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL: string
  readonly VITE_PROXY_TARGET?: string
  readonly VITE_BASE_PATH?: string
  readonly VITE_UPLOAD_PROXY_TARGET?: string
  readonly VITE_MINIO_BUCKET?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare module 'vue-router' {
  interface RouteMeta {
    /** 浏览器标题 */
    title?: string
    /** 公开页面（无需登录） */
    public?: boolean
  }
}

// 使本文件成为模块，保证对 vue-router 的 RouteMeta 声明为模块扩充而非覆盖
export {}
