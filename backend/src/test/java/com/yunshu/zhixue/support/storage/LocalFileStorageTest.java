package com.yunshu.zhixue.support.storage;

import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.config.properties.StorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalFileStorageTest {

    private static final byte[] PNG_HEADER = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @TempDir
    Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        properties.setType("local");
        properties.setLocalRoot(tempDir.toString());
        storage = new LocalFileStorage(properties);
    }

    @Test
    void storeImage_png_success() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", PNG_HEADER);
        FileStorage.StoredFile stored = storage.storeImage(file, FileStorage.StorageCategory.AVATAR);

        assertTrue(stored.url().startsWith("/uploads/avatars/"));
        assertTrue(stored.url().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(stored.relativePath())));
    }

    @Test
    void storeImage_unsupportedExtension_rejected() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", PNG_HEADER);
        BizException ex = assertThrows(BizException.class,
                () -> storage.storeImage(file, FileStorage.StorageCategory.IMAGE));
        assertEquals(ErrorCode.FILE_TYPE_NOT_ALLOWED, ex.getErrorCode());
    }

    @Test
    void storeImage_forgedExtension_rejected() {
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", "not an image".getBytes());
        BizException ex = assertThrows(BizException.class,
                () -> storage.storeImage(file, FileStorage.StorageCategory.IMAGE));
        assertEquals(ErrorCode.FILE_TYPE_NOT_ALLOWED, ex.getErrorCode());
    }

    @Test
    void storeImage_tooLarge_rejected() {
        StorageProperties smallLimit = new StorageProperties();
        smallLimit.setType("local");
        smallLimit.setLocalRoot(tempDir.toString());
        smallLimit.setMaxImageSize(4);
        LocalFileStorage limited = new LocalFileStorage(smallLimit);

        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", PNG_HEADER);
        BizException ex = assertThrows(BizException.class,
                () -> limited.storeImage(file, FileStorage.StorageCategory.IMAGE));
        assertEquals(ErrorCode.FILE_TOO_LARGE, ex.getErrorCode());
    }

    @Test
    void delete_removesStoredFile() {
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png", PNG_HEADER);
        FileStorage.StoredFile stored = storage.storeImage(file, FileStorage.StorageCategory.IMAGE);
        assertNotNull(stored.url());

        storage.delete(stored.url());
        assertTrue(Files.notExists(tempDir.resolve(stored.relativePath())));
    }

    @Test
    void delete_externalUrl_ignored() {
        storage.delete("https://example.com/a.png");
        storage.delete("/uploads/../secret.txt");
        storage.delete(null);
    }
}
