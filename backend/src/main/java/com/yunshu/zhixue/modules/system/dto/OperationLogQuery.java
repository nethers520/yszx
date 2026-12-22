package com.yunshu.zhixue.modules.system.dto;

import com.yunshu.zhixue.common.dto.PageQuery;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * A61 操作日志列表查询参数（继承 page / size）。
 */
@Getter
@Setter
public class OperationLogQuery extends PageQuery {

    /** 操作人账号或姓名（模糊匹配） */
    @Size(max = 50, message = "操作人关键字长度不能超过 50 个字符")
    private String operator;

    /** 模块编码 */
    @Size(max = 20, message = "模块编码长度不能超过 20 个字符")
    private String module;

    /** 操作编码 */
    @Size(max = 20, message = "操作编码长度不能超过 20 个字符")
    private String action;

    /** 操作日期起（YYYY-MM-DD，Asia/Shanghai 自然日，含边界） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    /** 操作日期止（YYYY-MM-DD，Asia/Shanghai 自然日，含边界） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;
}
