package com.yunshu.zhixue.support.storage;

import com.yunshu.zhixue.config.properties.StorageProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地磁盘存储实现（app.storage.type=local）：用于无 MinIO 环境的本地开发。
 * 生产 / Docker 部署默认使用 {@link MinioFileStorage}。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.storage", name = "type", havingValue = "local")
public class LocalFileStorage extends AbstractImageFileStorage {

    public LocalFileStorage(StorageProperties properties) {
        super(properties);
    }

    @Override
    protected void writeObject(String relativePath, byte[] content, String contentType) {
        Path root = storageRoot();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("非法的存储路径: " + relativePath);
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException ex) {
            log.error("本地文件写入失败: {}", target, ex);
            throw new IllegalStateException("文件保存失败", ex);
        }
    }

    @Override
    protected void removeObject(String relativePath) {
        Path root = storageRoot();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("本地文件删除失败: {}", target, ex);
        }
    }

    private Path storageRoot() {
        return Paths.get(properties.getLocalRoot()).toAbsolutePath().normalize();
    }
}
