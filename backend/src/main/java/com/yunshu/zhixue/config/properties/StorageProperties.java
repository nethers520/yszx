package com.yunshu.zhixue.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 文件存储配置（app.storage.*）：存储适配层通过 {@code app.storage.type} 选择
 * MinIO（默认）或本地磁盘（local，本地开发备选）。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    /** 存储类型：minio（默认）/ local */
    private String type = "minio";

    /** 本地存储根目录（type=local 时使用；容器内挂载数据卷，如 /app/uploads） */
    private String localRoot = "./data/uploads";

    /** 对外访问路径前缀（Nginx 将 /uploads/** 代理到 MinIO 或本地托管） */
    private String publicPath = "/uploads";

    /** 单张图片最大字节数（2MB） */
    private long maxImageSize = 2 * 1024 * 1024;

    /** 允许的图片扩展名（小写，不含点） */
    private List<String> allowedImageExtensions = List.of("jpg", "jpeg", "png", "webp");

    /** 上传子目录：头像 */
    private String avatarDir = "avatars";

    /** 上传子目录：课程 / 路线封面与题目配图 */
    private String imageDir = "images";

    /** MinIO 连接配置（type=minio 时使用） */
    private Minio minio = new Minio();

    @Getter
    @Setter
    public static class Minio {

        /** 服务地址，如 http://minio:9000 */
        private String endpoint = "http://localhost:9000";

        /** Access Key（由环境变量注入） */
        private String accessKey = "";

        /** Secret Key（由环境变量注入） */
        private String secretKey = "";

        /** 存储桶名称 */
        private String bucket = "yszx-uploads";
    }
}
