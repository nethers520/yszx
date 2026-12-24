package com.yunshu.zhixue.modules.questionbank.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.questionbank.dto.InterviewQuestionQuery;
import com.yunshu.zhixue.modules.questionbank.dto.InterviewQuestionSaveRequest;
import com.yunshu.zhixue.modules.questionbank.service.InterviewQuestionImportService;
import com.yunshu.zhixue.modules.questionbank.service.InterviewQuestionService;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionAdminDetailVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionImportResultVO;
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
 * B7 面试题库管理接口（A37～A42、A70）。
 */
@Tag(name = "B7 面试题库管理")
@RestController
@RequestMapping("/api/admin/interview-questions")
@RequiredArgsConstructor
public class InterviewQuestionController {

    private final InterviewQuestionService interviewQuestionService;
    private final InterviewQuestionImportService interviewQuestionImportService;

    /** A37 面试题列表 */
    @Operation(summary = "面试题列表")
    @PreAuthorize("hasAuthority('interview_q:view')")
    @GetMapping
    public ApiResponse<PageResult<InterviewQuestionAdminListItemVO>> list(@Valid InterviewQuestionQuery query) {
        return ApiResponse.ok(interviewQuestionService.list(query));
    }

    /** A38 新增面试题 */
    @Operation(summary = "新增面试题")
    @PreAuthorize("hasAuthority('interview_q:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<InterviewQuestionAdminDetailVO>> create(
            @Valid @RequestBody InterviewQuestionSaveRequest request, HttpServletRequest httpRequest) {
        InterviewQuestionAdminDetailVO data = interviewQuestionService.create(request,
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A39 面试题详情 */
    @Operation(summary = "面试题详情")
    @PreAuthorize("hasAuthority('interview_q:view')")
    @GetMapping("/{questionId}")
    public ApiResponse<InterviewQuestionAdminDetailVO> detail(@PathVariable Long questionId) {
        return ApiResponse.ok(interviewQuestionService.detail(questionId));
    }

    /** A40 编辑面试题 */
    @Operation(summary = "编辑面试题")
    @PreAuthorize("hasAuthority('interview_q:edit')")
    @PutMapping("/{questionId}")
    public ApiResponse<InterviewQuestionAdminDetailVO> update(@PathVariable Long questionId,
                                                              @Valid @RequestBody InterviewQuestionSaveRequest request,
                                                              HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.update(questionId, request,
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A42 删除面试题 */
    @Operation(summary = "删除面试题")
    @PreAuthorize("hasAuthority('interview_q:delete')")
    @DeleteMapping("/{questionId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long questionId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.delete(questionId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A73 批量删除面试题 */
    @Operation(summary = "批量删除面试题")
    @PreAuthorize("hasAuthority('interview_q:delete')")
    @DeleteMapping("/batch")
    public ApiResponse<com.yunshu.zhixue.common.vo.BatchDeleteResultVO> batchDelete(
            @Valid @RequestBody com.yunshu.zhixue.common.dto.BatchDeleteRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.batchDelete(request.getIds(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A70 批量导入面试题 */
    @Operation(summary = "批量导入面试题")
    @PreAuthorize("hasAuthority('interview_q:add')")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<InterviewQuestionImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                   HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionImportService.importExcel(file, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
