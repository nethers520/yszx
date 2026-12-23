package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.StageQuery;
import com.yunshu.zhixue.modules.content.dto.StageSaveRequest;
import com.yunshu.zhixue.modules.content.service.StageService;
import com.yunshu.zhixue.modules.content.vo.StageAdminItemVO;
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
 * B3 阶段管理接口（A13～A17）：阶段列表 / 新增挂在学科路径下，编辑 / 上下架 / 删除按阶段 ID 操作。
 */
@Tag(name = "B3 阶段管理")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class StageController {

    private final StageService stageService;

    /** A13 阶段列表 */
    @Operation(summary = "阶段列表")
    @PreAuthorize("hasAuthority('stage:view')")
    @GetMapping("/subjects/{subjectId}/stages")
    public ApiResponse<PageResult<StageAdminItemVO>> list(@PathVariable Long subjectId, @Valid StageQuery query) {
        return ApiResponse.ok(stageService.list(subjectId, query));
    }

    /** A14 新增阶段 */
    @Operation(summary = "新增阶段")
    @PreAuthorize("hasAuthority('stage:add')")
    @PostMapping("/subjects/{subjectId}/stages")
    public ResponseEntity<ApiResponse<StageAdminItemVO>> create(@PathVariable Long subjectId,
                                                                @Valid @RequestBody StageSaveRequest request,
                                                                HttpServletRequest httpRequest) {
        StageAdminItemVO data = stageService.create(subjectId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A15 编辑阶段 */
    @Operation(summary = "编辑阶段")
    @PreAuthorize("hasAuthority('stage:edit')")
    @PutMapping("/stages/{stageId}")
    public ApiResponse<StageAdminItemVO> update(@PathVariable Long stageId,
                                                @Valid @RequestBody StageSaveRequest request,
                                                HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.update(stageId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A16 阶段上架 / 下架 */
    @Operation(summary = "阶段上架/下架")
    @PreAuthorize("hasAuthority('stage:toggle')")
    @PatchMapping("/stages/{stageId}/status")
    public ApiResponse<ContentStatusVO> updateStatus(@PathVariable Long stageId,
                                                     @Valid @RequestBody ContentStatusRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.updateStatus(stageId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A17 删除阶段 */
    @Operation(summary = "删除阶段")
    @PreAuthorize("hasAuthority('stage:delete')")
    @DeleteMapping("/stages/{stageId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long stageId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.delete(stageId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }
}
