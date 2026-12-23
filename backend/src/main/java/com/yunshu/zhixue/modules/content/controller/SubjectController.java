package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.SubjectQuery;
import com.yunshu.zhixue.modules.content.dto.SubjectSaveRequest;
import com.yunshu.zhixue.modules.content.service.SubjectService;
import com.yunshu.zhixue.modules.content.vo.SubjectAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.SubjectStatsVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * B3 学科管理接口（A07～A12）。
 */
@Tag(name = "B3 学科管理")
@RestController
@RequestMapping("/api/admin/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    /** A07 学科列表 */
    @Operation(summary = "学科列表")
    @PreAuthorize("hasAuthority('subject:view')")
    @GetMapping
    public ApiResponse<PageResult<SubjectAdminItemVO>> list(@Valid SubjectQuery query) {
        return ApiResponse.ok(subjectService.list(query));
    }

    /** A08 新增学科 */
    @Operation(summary = "新增学科")
    @PreAuthorize("hasAuthority('subject:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<SubjectAdminItemVO>> create(@Valid @RequestBody SubjectSaveRequest request,
                                                                  HttpServletRequest httpRequest) {
        SubjectAdminItemVO data = subjectService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A67 学科管理全局统计（学科总数 / 有阶段的学科 / 阶段总数 / 题目总数） */
    @Operation(summary = "学科管理统计")
    @PreAuthorize("hasAuthority('subject:view')")
    @GetMapping("/stats")
    public ApiResponse<SubjectStatsVO> stats() {
        return ApiResponse.ok(subjectService.stats());
    }

    /** A09 学科详情 */
    @Operation(summary = "学科详情")
    @PreAuthorize("hasAuthority('subject:view')")
    @GetMapping("/{subjectId}")
    public ApiResponse<SubjectAdminItemVO> detail(@PathVariable Long subjectId) {
        return ApiResponse.ok(subjectService.detail(subjectId));
    }

    /** A10 编辑学科 */
    @Operation(summary = "编辑学科")
    @PreAuthorize("hasAuthority('subject:edit')")
    @PutMapping("/{subjectId}")
    public ApiResponse<SubjectAdminItemVO> update(@PathVariable Long subjectId,
                                                  @Valid @RequestBody SubjectSaveRequest request,
                                                  HttpServletRequest httpRequest) {
        return ApiResponse.ok(subjectService.update(subjectId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A11 学科上架 / 下架 */
    @Operation(summary = "学科上架/下架")
    @PreAuthorize("hasAuthority('subject:toggle')")
    @PatchMapping("/{subjectId}/status")
    public ApiResponse<ContentStatusVO> updateStatus(@PathVariable Long subjectId,
                                                     @Valid @RequestBody ContentStatusRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(subjectService.updateStatus(subjectId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A12 删除学科 */
    @Operation(summary = "删除学科")
    @PreAuthorize("hasAuthority('subject:delete')")
    @DeleteMapping("/{subjectId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long subjectId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(subjectService.delete(subjectId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
