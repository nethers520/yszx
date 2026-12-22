package com.yunshu.zhixue.support.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * S2 文件与图片资源 —— 存储适配层接口。
 *
 * <p>默认实现为 MinIO（{@link MinioFileStorage}），本地开发可切换为本地磁盘实现
 * （{@link LocalFileStorage}，配置 {@code app.storage.type=local}）。业务模块只依赖本接口，
 * 不感知存储介质。</p>
 */
public interface FileStorage {

    /**
     * 校验并保存图片。
     *
     * @param file     上传文件（jpg / jpeg / png / webp，≤ 2MB）
     * @param category 存储分类（头像 / 图片）
     * @return 保存结果（可访问 URL）
     */
    StoredFile storeImage(MultipartFile file, StorageCategory category);

    /**
     * 根据公开访问 URL 删除已保存的文件（文件不存在时忽略）。
     */
    void delete(String publicUrl);

    /** 存储分类（对应 app.storage.avatar-dir / image-dir）。 */
    enum StorageCategory {
        AVATAR,
        IMAGE
    }

    /** 保存结果：url 为公开访问地址，如 /uploads/avatars/xxx.png。 */
    record StoredFile(String url, String relativePath, String originalFilename, long size) {
    }
}
