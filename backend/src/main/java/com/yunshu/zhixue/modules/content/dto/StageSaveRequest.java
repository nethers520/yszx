package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * A14 / A15 阶段新增与编辑请求体（A15 为全量提交：status 必填，由服务层校验）。
 */
@Data
public class StageSaveRequest {

    @NotBlank(message = "请输入阶段名称")
    @Size(max = 50, message = "阶段名称长度不能超过 50 个字符")
    private String name;

    @NotNull(message = "请输入排序号")
    @Min(value = 1, message = "排序号最小为 1")
    @Max(value = 999, message = "排序号最大为 999")
    private Integer sortOrder;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
