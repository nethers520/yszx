package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * A08 / A10 学科新增与编辑请求体（A10 为全量提交：interviewDrawCount 与 status 必填，由服务层校验）。
 */
@Data
public class SubjectSaveRequest {

    @NotBlank(message = "请输入学科名称")
    @Size(max = 50, message = "学科名称长度不能超过 50 个字符")
    private String name;

    /** 图标（Emoji，选填，空串或省略表示清空） */
    @Size(max = 16, message = "图标长度不能超过 16 个字符")
    private String icon;

    @Min(value = 1, message = "面试抽题数最小为 1")
    @Max(value = 20, message = "面试抽题数最大为 20")
    private Integer interviewDrawCount;

    @NotNull(message = "请输入排序号")
    @Min(value = 1, message = "排序号最小为 1")
    @Max(value = 999, message = "排序号最大为 999")
    private Integer sortOrder;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
