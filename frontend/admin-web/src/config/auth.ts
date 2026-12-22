/**
 * 认证相关临时开关。
 *
 * AUTH_BYPASS：仅开发环境（import.meta.env.DEV）且 .env.development 中
 * VITE_AUTH_BYPASS=true 时生效，用于后台认证（B1）实现前免登录预览页面布局。
 * 生产构建中恒为 false；B1 后台认证完成后请将 .env.development 中的该变量改为 false 或移除。
 */
export const AUTH_BYPASS = import.meta.env.DEV && import.meta.env.VITE_AUTH_BYPASS === 'true'
