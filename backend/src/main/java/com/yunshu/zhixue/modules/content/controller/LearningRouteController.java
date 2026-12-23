package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.dto.ContentStatusRequest;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.RouteQuery;
import com.yunshu.zhixue.modules.content.dto.RouteSaveRequest;
import com.yunshu.zhixue.modules.content.dto.RouteCoursesUpdateRequest;
import com.yunshu.zhixue.modules.content.service.LearningRouteService;
import com.yunshu.zhixue.modules.content.vo.RouteAdminDetailVO;
import com.yunshu.zhixue.modules.content.vo.RouteAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.RouteArrangeVO;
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
 * B4 学习路线管理接口（A18～A24）。
 */
@Tag(name = "B4 学习路线管理")
@RestController
@RequestMapping("/api/admin/learning-routes")
@RequiredArgsConstructor
public class LearningRouteController {

    private final LearningRouteService learningRouteService;

    /** A18 学习路线列表 */
    @Operation(summary = "学习路线列表")
    @PreAuthorize("hasAuthority('route:view')")
    @GetMapping
    public ApiResponse<PageResult<RouteAdminItemVO>> list(@Valid RouteQuery query) {
        return ApiResponse.ok(learningRouteService.list(query));
    }

    /** A19 新增学习路线 */
    @Operation(summary = "新增学习路线")
    @PreAuthorize("hasAuthority('route:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<RouteAdminDetailVO>> create(@Valid @RequestBody RouteSaveRequest request,
                                                                  HttpServletRequest httpRequest) {
        RouteAdminDetailVO data = learningRouteService.create(request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(data));
    }

    /** A20 学习路线详情 */
    @Operation(summary = "学习路线详情")
    @PreAuthorize("hasAuthority('route:view')")
    @GetMapping("/{routeId}")
    public ApiResponse<RouteAdminDetailVO> detail(@PathVariable Long routeId) {
        return ApiResponse.ok(learningRouteService.detail(routeId));
    }

    /** A21 编辑学习路线 */
    @Operation(summary = "编辑学习路线")
    @PreAuthorize("hasAuthority('route:edit')")
    @PutMapping("/{routeId}")
    public ApiResponse<RouteAdminDetailVO> update(@PathVariable Long routeId,
                                                  @Valid @RequestBody RouteSaveRequest request,
                                                  HttpServletRequest httpRequest) {
        return ApiResponse.ok(learningRouteService.update(routeId, request, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A22 路线上架 / 下架 */
    @Operation(summary = "路线上架/下架")
    @PreAuthorize("hasAuthority('route:toggle')")
    @PatchMapping("/{routeId}/status")
    public ApiResponse<ContentStatusVO> updateStatus(@PathVariable Long routeId,
                                                     @Valid @RequestBody ContentStatusRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(learningRouteService.updateStatus(routeId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A23 删除学习路线 */
    @Operation(summary = "删除学习路线")
    @PreAuthorize("hasAuthority('route:delete')")
    @DeleteMapping("/{routeId}")
    public ApiResponse<DeletedVO> delete(@PathVariable Long routeId, HttpServletRequest httpRequest) {
        return ApiResponse.ok(learningRouteService.delete(routeId, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A24 课程编排 */
    @Operation(summary = "课程编排")
    @PreAuthorize("hasAuthority('route:arrange')")
    @PutMapping("/{routeId}/courses")
    public ApiResponse<RouteArrangeVO> arrange(@PathVariable Long routeId,
                                               @Valid @RequestBody RouteCoursesUpdateRequest request,
                                               HttpServletRequest httpRequest) {
        return ApiResponse.ok(learningRouteService.arrange(routeId, request.getCourseIds(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }
}
