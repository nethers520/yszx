package com.yunshu.zhixue.support.storage;

import com.yunshu.zhixue.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * S2 图片上传接口（A06）：后台登录即可调用，返回图片访问地址 url。
 */
@Tag(name = "S2 文件与图片资源")
@RestController
@RequestMapping("/api/admin/files")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileStorage fileStorage;

    /** A06 上传图片（类型 jpg/jpeg/png/webp，大小 ≤ 2MB） */
    @Operation(summary = "上传图片")
    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadedImageVO> uploadImage(@RequestParam("file") MultipartFile file) {
        FileStorage.StoredFile stored = fileStorage.storeImage(file, FileStorage.StorageCategory.IMAGE);
        return ApiResponse.ok(new UploadedImageVO(stored.url()));
    }
}
