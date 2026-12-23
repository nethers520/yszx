package com.yunshu.zhixue.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 内容上架 / 下架请求体（学科、阶段、路线、课程、刷题题目、面试题通用）：{ "status": "on" | "off" }。
 */
@Data
public class ContentStatusRequest {

    @NotBlank(message = "请选择状态")
    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
