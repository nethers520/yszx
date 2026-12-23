package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.CourseQuery;
import com.yunshu.zhixue.modules.content.dto.CourseSaveRequest;
import com.yunshu.zhixue.modules.content.service.CourseImportService;
import com.yunshu.zhixue.modules.content.service.CourseService;
import com.yunshu.zhixue.modules.content.vo.CourseAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.CourseImportResultVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * B5 B 站课程库管理接口（A25～A30、A68）。
 */
@Tag(name = "B5 B 站课程库管理")
@RestController
@RequestMapping("/api/admin/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final CourseImportService courseImportService;

    /** A25 课程列表 */
    @Operation(summary = "课程列表")
    @PreAuthorize("hasAuthority('course:view')")
    @GetMapping
    public ApiResponse<PageResult<CourseAdminItemVO>> list(@Valid CourseQuery query) {
        return ApiResponse.ok(courseService.list(query));
    }

    /** A26 新增课程 */
    @Operation(summary = "新增课程")
    @PreAuthorize("hasAuthority('course:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<CourseAdminItemVO>> create(@Valid @RequestBody CourseSaveRequest request,
                                                                 HttpServletRequest httpRequest) {
        CourseAdminItemVO data = courseService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A27 课程详情 */
    @Operation(summary = "课程详情")
    @PreAuthorize("hasAuthority('course:view')")
    @GetMapping("/{courseId}")
    public ApiResponse<CourseAdminItemVO> detail(@PathVariable Long courseId) {
        return ApiResponse.ok(courseService.detail(courseId));
    }

    /** A28 编辑课程 */
    @Operation(summary = "编辑课程")
    @PreAuthorize("hasAuthority('course:edit')")
    @PutMapping("/{courseId}")
    public ApiResponse<CourseAdminItemVO> update(@PathVariable Long courseId,
                                                 @Valid @RequestBody CourseSaveRequest request,
                                                 HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.update(courseId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A29 课程上架 / 下架 */
    @Operation(summary = "课程上架/下架")
    @PreAuthorize("hasAuthority('course:toggle')")
    @PatchMapping("/{courseId}/status")
    public ApiResponse<ContentStatusVO> updateStatus(@PathVariable Long courseId,
                                                     @Valid @RequestBody ContentStatusRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.updateStatus(courseId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A30 删除课程 */
    @Operation(summary = "删除课程")
    @PreAuthorize("hasAuthority('course:delete')")
    @DeleteMapping("/{courseId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long courseId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.delete(courseId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A68 批量导入课程 */
    @Operation(summary = "批量导入课程")
    @PreAuthorize("hasAuthority('course:add')")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CourseImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                                        HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseImportService.importExcel(file, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
