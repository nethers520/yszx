package com.yunshu.zhixue.modules.studentadmin.controller;

import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.IpUtils;
import com.yunshu.zhixue.modules.studentadmin.dto.StudentPasswordResetRequest;
import com.yunshu.zhixue.modules.studentadmin.dto.StudentQuery;
import com.yunshu.zhixue.modules.studentadmin.dto.StudentStatusRequest;
import com.yunshu.zhixue.modules.studentadmin.service.StudentAdminService;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewReportVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentAdminItemVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentDetailVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentExportRowVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentPasswordResetVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentStatusVO;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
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
 * B8 学员管理接口（A43～A48）。
 */
@Tag(name = "B8 学员管理")
@RestController
@RequestMapping("/api/admin/students")
@RequiredArgsConstructor
public class StudentAdminController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter CSV_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String CSV_HEADER =
            "手机号,昵称,状态,注册时间,最近登录时间,已学完课程数,累计作答次数,正确率,面试次数";

    private final StudentAdminService studentAdminService;

    /** A43 学员列表 */
    @Operation(summary = "学员列表")
    @PreAuthorize("hasAuthority('student:view')")
    @GetMapping
    public ApiResponse<PageResult<StudentAdminItemVO>> list(@Valid StudentQuery query) {
        return ApiResponse.ok(studentAdminService.list(query));
    }

    /** A48 导出学员列表（CSV 文件流，不使用统一 JSON 包装） */
    @Operation(summary = "导出学员列表")
    @PreAuthorize("hasAuthority('student:export')")
    @GetMapping("/export")
    public void export(@Valid StudentQuery query, HttpServletRequest httpRequest,
                       HttpServletResponse response) throws IOException {
        List<StudentExportRowVO> rows = studentAdminService.export(query, SecurityUtils.currentAdminId(),
                IpUtils.getClientIp(httpRequest));

        String filename = "students_" + LocalDateTime.now(BUSINESS_ZONE).format(FILE_TIME_FORMATTER) + ".csv";
        response.setStatus(HttpStatus.OK.value());
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");

        StringBuilder csv = new StringBuilder("\uFEFF").append(CSV_HEADER).append("\r\n");
        for (StudentExportRowVO row : rows) {
            csv.append(csvField(row.getPhone())).append(',')
                    .append(csvField(row.getNickname())).append(',')
                    .append(csvField(statusLabel(row.getStatus()))).append(',')
                    .append(csvField(formatTime(row.getCreatedAt()))).append(',')
                    .append(csvField(formatTime(row.getLastLoginAt()))).append(',')
                    .append(csvField(String.valueOf(row.getCompletedCourseCount()))).append(',')
                    .append(csvField(String.valueOf(row.getTotalAnswers()))).append(',')
                    .append(csvField(row.getCorrectRate() == null ? "" : row.getCorrectRate() + "%")).append(',')
                    .append(csvField(String.valueOf(row.getInterviewCount()))).append("\r\n");
        }
        response.getWriter().write(csv.toString());
        response.getWriter().flush();
    }

    /** A44 学员详情（聚合） */
    @Operation(summary = "学员详情")
    @PreAuthorize("hasAuthority('student:detail')")
    @GetMapping("/{studentId}")
    public ApiResponse<StudentDetailVO> detail(@PathVariable Long studentId) {
        return ApiResponse.ok(studentAdminService.detail(studentId));
    }

    /** A45 查看学员面试报告 */
    @Operation(summary = "查看学员面试报告")
    @PreAuthorize("hasAuthority('student:detail')")
    @GetMapping("/{studentId}/interviews/{interviewId}/report")
    public ApiResponse<InterviewReportVO> report(@PathVariable Long studentId, @PathVariable Long interviewId) {
        return ApiResponse.ok(studentAdminService.report(studentId, interviewId));
    }

    /** A46 启用 / 禁用学员 */
    @Operation(summary = "启用/禁用学员")
    @PreAuthorize("hasAuthority('student:toggle')")
    @PatchMapping("/{studentId}/status")
    public ApiResponse<StudentStatusVO> updateStatus(@PathVariable Long studentId,
                                                     @Valid @RequestBody StudentStatusRequest request,
                                                     HttpServletRequest httpRequest) {
        return ApiResponse.ok(studentAdminService.updateStatus(studentId, request.getStatus(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    /** A47 重置学员密码 */
    @Operation(summary = "重置学员密码")
    @PreAuthorize("hasAuthority('student:reset')")
    @PutMapping("/{studentId}/password")
    public ApiResponse<StudentPasswordResetVO> resetPassword(@PathVariable Long studentId,
                                                             @Valid @RequestBody StudentPasswordResetRequest request,
                                                             HttpServletRequest httpRequest) {
        return ApiResponse.ok(studentAdminService.resetPassword(studentId, request.getNewPassword(),
                SecurityUtils.currentAdminId(), IpUtils.getClientIp(httpRequest)));
    }

    // ---------------- CSV 辅助 ----------------

    private String formatTime(LocalDateTime utcTime) {
        if (utcTime == null) {
            return "";
        }
        return utcTime.atOffset(ZoneOffset.UTC)
                .atZoneSameInstant(BUSINESS_ZONE)
                .format(CSV_TIME_FORMATTER);
    }

    private String statusLabel(String status) {
        if ("enabled".equals(status)) {
            return "启用";
        }
        if ("disabled".equals(status)) {
            return "禁用";
        }
        return status == null ? "" : status;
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
