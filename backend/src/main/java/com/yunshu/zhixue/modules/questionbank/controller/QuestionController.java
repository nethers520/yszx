package com.yunshu.zhixue.modules.questionbank.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionQuery;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionSaveRequest;
import com.yunshu.zhixue.modules.questionbank.service.QuestionImportService;
import com.yunshu.zhixue.modules.questionbank.service.QuestionService;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminDetailVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionImportResultVO;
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
 * B6 刷题题库管理接口（A31～A36、A69）。
 */
@Tag(name = "B6 刷题题库管理")
@RestController
@RequestMapping("/api/admin/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionImportService questionImportService;

    /** A31 题目列表 */
    @Operation(summary = "题目列表")
    @PreAuthorize("hasAuthority('question:view')")
    @GetMapping
    public ApiResponse<PageResult<QuestionAdminListItemVO>> list(@Valid QuestionQuery query) {
        return ApiResponse.ok(questionService.list(query));
    }

    /** A32 新增题目 */
    @Operation(summary = "新增题目")
    @PreAuthorize("hasAuthority('question:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<QuestionAdminDetailVO>> create(@Valid @RequestBody QuestionSaveRequest request,
                                                                     HttpServletRequest httpRequest) {
        QuestionAdminDetailVO data = questionService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A33 题目详情 */
    @Operation(summary = "题目详情")
    @PreAuthorize("hasAuthority('question:view')")
    @GetMapping("/{questionId}")
    public ApiResponse<QuestionAdminDetailVO> detail(@PathVariable Long questionId) {
        return ApiResponse.ok(questionService.detail(questionId));
    }

    /** A34 编辑题目 */
    @Operation(summary = "编辑题目")
    @PreAuthorize("hasAuthority('question:edit')")
    @PutMapping("/{questionId}")
    public ApiResponse<QuestionAdminDetailVO> update(@PathVariable Long questionId,
                                                     @Valid @RequestBody QuestionSaveRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(questionService.update(questionId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A36 删除题目 */
    @Operation(summary = "删除题目")
    @PreAuthorize("hasAuthority('question:delete')")
    @DeleteMapping("/{questionId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long questionId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(questionService.delete(questionId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A72 批量删除题目 */
    @Operation(summary = "批量删除题目")
    @PreAuthorize("hasAuthority('question:delete')")
    @DeleteMapping("/batch")
    public ApiResponse<com.yunshu.zhixue.common.vo.BatchDeleteResultVO> batchDelete(
            @Valid @RequestBody com.yunshu.zhixue.common.dto.BatchDeleteRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(questionService.batchDelete(request.getIds(), SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A69 批量导入题目 */
    @Operation(summary = "批量导入题目")
    @PreAuthorize("hasAuthority('question:add')")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<QuestionImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                                          HttpServletRequest httpRequest) {
        return ApiResponse.ok(questionImportService.importExcel(file, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
