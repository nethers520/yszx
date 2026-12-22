package com.yunshu.zhixue.support.storage;

import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.config.properties.StorageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 图片存储公共逻辑：类型（扩展名 / Content-Type / 文件头魔数）、大小校验与随机命名。
 * 子类只负责具体的存储介质读写（MinIO / 本地磁盘）。
 */
@RequiredArgsConstructor
public abstract class AbstractImageFileStorage implements FileStorage {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    protected final StorageProperties properties;

    @Override
    public final StoredFile storeImage(MultipartFile file, StorageCategory category) {
        if (file == null || file.isEmpty()) {
            throw BizException.validation("file", "未选择文件");
        }
        if (file.getSize() > properties.getMaxImageSize()) {
            throw new BizException(ErrorCode.FILE_TOO_LARGE);
        }
        String originalFilename = file.getOriginalFilename();
        String extension = extractExtension(originalFilename);
        if (!properties.getAllowedImageExtensions().contains(extension)) {
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType)
                && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("读取上传文件失败", ex);
        }
        if (!matchesImageSignature(extension, content)) {
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String categoryDir = category == StorageCategory.AVATAR
                ? properties.getAvatarDir()
                : properties.getImageDir();
        String storedFilename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        String relativePath = categoryDir + "/" + storedFilename;
        writeObject(relativePath, content, resolveContentType(extension));

        String url = trimTrailingSlash(properties.getPublicPath()) + "/" + relativePath;
        return new StoredFile(url, relativePath, originalFilename, file.getSize());
    }

    @Override
    public final void delete(String publicUrl) {
        String relativePath = resolveRelativePath(publicUrl);
        if (relativePath != null) {
            removeObject(relativePath);
        }
    }

    /** 将文件内容写入存储介质。relativePath 形如 avatars/xxx.png。 */
    protected abstract void writeObject(String relativePath, byte[] content, String contentType);

    /** 从存储介质删除对象（不存在时忽略）。 */
    protected abstract void removeObject(String relativePath);

    private String resolveRelativePath(String publicUrl) {
        if (!StringUtils.hasText(publicUrl)) {
            return null;
        }
        String prefix = trimTrailingSlash(properties.getPublicPath()) + "/";
        if (!publicUrl.startsWith(prefix)) {
            return null;
        }
        String relativePath = publicUrl.substring(prefix.length());
        // 只允许配置的上传子目录下的对象，防止越权删除
        String avatarPrefix = properties.getAvatarDir() + "/";
        String imagePrefix = properties.getImageDir() + "/";
        if (!relativePath.startsWith(avatarPrefix) && !relativePath.startsWith(imagePrefix)) {
            return null;
        }
        if (relativePath.contains("..") || relativePath.contains("\\")) {
            return null;
        }
        return relativePath;
    }

    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        // 只取文件名部分，避免客户端传入路径
        String name = filename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String resolveContentType(String extension) {
        return switch (extension) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    /** 通过文件头魔数校验真实图片类型，防止伪造扩展名。 */
    private boolean matchesImageSignature(String extension, byte[] content) {
        if (content == null) {
            return false;
        }
        return switch (extension) {
            case "jpg", "jpeg" -> content.length >= 3
                    && (content[0] & 0xFF) == 0xFF && (content[1] & 0xFF) == 0xD8 && (content[2] & 0xFF) == 0xFF;
            case "png" -> content.length >= 8
                    && (content[0] & 0xFF) == 0x89 && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                    && content[4] == 0x0D && content[5] == 0x0A && content[6] == 0x1A && content[7] == 0x0A;
            case "webp" -> content.length >= 12
                    && content[0] == 'R' && content[1] == 'I' && content[2] == 'F' && content[3] == 'F'
                    && content[8] == 'W' && content[9] == 'E' && content[10] == 'B' && content[11] == 'P';
            default -> false;
        };
    }

    private String trimTrailingSlash(String path) {
        if (path == null) {
            return "";
        }
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }
}
