package com.yunshu.zhixue.modules.studentadmin.dto;

import com.yunshu.zhixue.common.dto.PageQuery;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * A43 学员列表查询参数（继承 page / size；A48 导出复用同一筛选条件）。
 */
@Getter
@Setter
public class StudentQuery extends PageQuery {

    /** 手机号或昵称关键字（模糊匹配） */
    @Size(max = 50, message = "关键字长度不能超过 50 个字符")
    private String keyword;

    /** 账号状态：enabled / disabled */
    @Pattern(regexp = "^(enabled|disabled)$", message = "账号状态只能为 enabled 或 disabled")
    private String status;

    /** 注册日期起（YYYY-MM-DD，Asia/Shanghai 自然日，含边界） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate registeredFrom;

    /** 注册日期止（YYYY-MM-DD，Asia/Shanghai 自然日，含边界） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate registeredTo;
}
