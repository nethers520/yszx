package com.yunshu.zhixue.support.storage;

import com.yunshu.zhixue.config.properties.StorageProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;

/**
 * MinIO 对象存储实现（app.storage.type=minio，默认）。
 *
 * <p>对象键形如 {@code avatars/xxx.png}；公开访问地址为 {@code /uploads/avatars/xxx.png}，
 * 由 Nginx 将 /uploads/ 反向代理到 MinIO 桶（桶策略为匿名只读）。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.storage", name = "type", havingValue = "minio", matchIfMissing = true)
public class MinioFileStorage extends AbstractImageFileStorage {

    private final StorageProperties.Minio minio;
    private volatile MinioClient minioClient;
    private volatile boolean bucketReady = false;

    public MinioFileStorage(StorageProperties properties) {
        super(properties);
        this.minio = properties.getMinio();
    }

    @Override
    protected void writeObject(String relativePath, byte[] content, String contentType) {
        MinioClient client = ensureBucket();
        try (ByteArrayInputStream in = new ByteArrayInputStream(content)) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(minio.getBucket())
                    .object(relativePath)
                    .stream(in, content.length, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception ex) {
            log.error("MinIO 上传失败: bucket={}, object={}", minio.getBucket(), relativePath, ex);
            throw new IllegalStateException("文件保存失败", ex);
        }
    }

    @Override
    protected void removeObject(String relativePath) {
        try {
            ensureBucket().removeObject(RemoveObjectArgs.builder()
                    .bucket(minio.getBucket())
                    .object(relativePath)
                    .build());
        } catch (Exception ex) {
            log.warn("MinIO 删除失败: bucket={}, object={}", minio.getBucket(), relativePath, ex);
        }
    }

    /**
     * 首次写入前确保客户端可用、桶存在且为匿名只读（允许通过 /uploads/** 公开展示图片）。
     * 采用惰性初始化，避免未配置 MinIO 的本地环境启动失败。
     */
    private MinioClient ensureBucket() {
        if (bucketReady && minioClient != null) {
            return minioClient;
        }
        synchronized (this) {
            if (bucketReady && minioClient != null) {
                return minioClient;
            }
            try {
                if (minioClient == null) {
                    // 未注入凭证时由 SDK 从环境变量 MINIO_ACCESS_KEY / MINIO_SECRET_KEY 读取
                    MinioClient.Builder builder = MinioClient.builder().endpoint(minio.getEndpoint());
                    if (hasText(minio.getAccessKey()) && hasText(minio.getSecretKey())) {
                        builder.credentials(minio.getAccessKey(), minio.getSecretKey());
                    }
                    minioClient = builder.build();
                }
                boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                        .bucket(minio.getBucket()).build());
                if (!exists) {
                    minioClient.makeBucket(MakeBucketArgs.builder()
                            .bucket(minio.getBucket()).build());
                }
                minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                        .bucket(minio.getBucket())
                        .config(buildPublicReadPolicy(minio.getBucket()))
                        .build());
                bucketReady = true;
                log.info("MinIO 存储桶就绪: bucket={}", minio.getBucket());
                return minioClient;
            } catch (Exception ex) {
                log.error("MinIO 存储桶初始化失败: bucket={}, endpoint={}", minio.getBucket(), minio.getEndpoint(), ex);
                throw new IllegalStateException("文件存储服务不可用", ex);
            }
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String buildPublicReadPolicy(String bucket) {
        return """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/*"]
                    }
                  ]
                }
                """.formatted(bucket);
    }
}
