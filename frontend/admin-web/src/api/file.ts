import { request } from '@/utils/request'

/** A06 后台图片上传：返回可访问地址 url（jpg/jpeg/png/webp，≤ 2MB） */
export function uploadAdminImage(file: File): Promise<{ url: string }> {
  const formData = new FormData()
  formData.append('file', file)
  return request<{ url: string }>({
    url: '/admin/files/images',
    method: 'post',
    data: formData,
    timeout: 60000,
  })
}
