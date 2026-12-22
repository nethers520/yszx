package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.OperationResult;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.system.dto.OperationLogBatchDeleteRequest;
import com.yunshu.zhixue.modules.system.dto.OperationLogQuery;
import com.yunshu.zhixue.modules.system.service.OperationLogService;
import com.yunshu.zhixue.modules.system.vo.DeletedCountVO;
import com.yunshu.zhixue.modules.system.vo.OperationLogVO;
import com.yunshu.zhixue.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * B11 操作日志接口（A61 列表；A64 导出 / A65 批量删除 / A66 一键删除，后三者仅内置超级管理员可用）。
 */
@Tag(name = "B11 操作日志")
@RestController
@RequestMapping("/api/admin/operation-logs")
@RequiredArgsConstructor
public class OperationLogController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter CSV_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String CSV_HEADER = "操作时间,操作人姓名,操作人账号,模块,操作类型,操作对象,结果,IP";

    private final OperationLogService operationLogService;

    /** A61 操作日志列表 */
    @Operation(summary = "操作日志列表")
    @PreAuthorize("hasAuthority('log:view')")
    @GetMapping
    public ApiResponse<PageResult<OperationLogVO>> list(@Valid OperationLogQuery query) {
        return ApiResponse.ok(operationLogService.list(query));
    }

    /** A64 导出操作日志（仅内置超级管理员）：按筛选条件导出全部匹配记录为 CSV 文件流（不走统一 JSON 包装） */
    @Operation(summary = "导出操作日志（仅内置超级管理员）")
    @GetMapping("/export")
    public void export(@Valid OperationLogQuery query, HttpServletRequest httpRequest,
                       HttpServletResponse response) throws IOException {
        List<OperationLogVO> logs = operationLogService.export(query, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));

        String filename = "operation-logs-" + LocalDateTime.now(BUSINESS_ZONE).format(FILE_TIME_FORMATTER) + ".csv";
        response.setStatus(HttpStatus.OK.value());
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");

        StringBuilder csv = new StringBuilder("\uFEFF").append(CSV_HEADER).append("\r\n");
        for (OperationLogVO log : logs) {
            csv.append(csvField(formatTime(log.createdAt()))).append(',')
                    .append(csvField(log.operatorName())).append(',')
                    .append(csvField(log.operatorAccount())).append(',')
                    .append(csvField(OperationModule.labelOf(log.module()))).append(',')
                    .append(csvField(OperationAction.labelOf(log.action()))).append(',')
                    .append(csvField(log.target())).append(',')
                    .append(csvField(formatResult(log.result()))).append(',')
                    .append(csvField(log.ip())).append("\r\n");
        }
        response.getWriter().write(csv.toString());
        response.getWriter().flush();
    }

    /** A65 批量删除操作日志（仅内置超级管理员） */
    @Operation(summary = "批量删除操作日志（仅内置超级管理员）")
    @DeleteMapping
    public ApiResponse<DeletedCountVO> deleteBatch(@Valid @RequestBody OperationLogBatchDeleteRequest request,
                                                   HttpServletRequest httpRequest) {
        return ApiResponse.ok(operationLogService.deleteBatch(request.getIds(), SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    /** A66 一键删除全部操作日志（仅内置超级管理员） */
    @Operation(summary = "一键删除全部操作日志（仅内置超级管理员）")
    @DeleteMapping("/all")
    public ApiResponse<DeletedCountVO> deleteAll(HttpServletRequest httpRequest) {
        return ApiResponse.ok(operationLogService.deleteAll(SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest)));
    }

    // ---------------- CSV 辅助 ----------------

    /** UTC 时间格式化为业务时区（Asia/Shanghai）yyyy-MM-dd HH:mm:ss */
    private String formatTime(LocalDateTime utcTime) {
        if (utcTime == null) {
            return "";
        }
        return utcTime.atOffset(ZoneOffset.UTC)
                .atZoneSameInstant(BUSINESS_ZONE)
                .format(CSV_TIME_FORMATTER);
    }

    private String formatResult(String result) {
        if (OperationResult.SUCCESS.getCode().equals(result)) {
            return "成功";
        }
        if (OperationResult.FAILURE.getCode().equals(result)) {
            return "失败";
        }
        return result;
    }

    /** CSV 字段转义：含逗号、引号、换行时加双引号包裹，内部引号双写 */
    private String csvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needQuote = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needQuote ? "\"" + escaped + "\"" : escaped;
    }
}
