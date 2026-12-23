package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * A19 / A21 学习路线新增与编辑请求体（A21 为全量提交：status 必填，由服务层校验）。
 */
@Data
public class RouteSaveRequest {

    @NotBlank(message = "请输入路线名称")
    @Size(max = 50, message = "路线名称长度不能超过 50 个字符")
    private String name;

    /** 图标（Emoji，选填，空串或省略表示清空） */
    @Size(max = 16, message = "图标长度不能超过 16 个字符")
    private String icon;

    @NotNull(message = "请选择所属学科")
    private Long subjectId;

    @Size(max = 500, message = "封面图地址长度不能超过 500 个字符")
    private String coverImageUrl;

    @NotNull(message = "请输入排序号")
    @Min(value = 1, message = "排序号最小为 1")
    @Max(value = 999, message = "排序号最大为 999")
    private Integer sortOrder;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
