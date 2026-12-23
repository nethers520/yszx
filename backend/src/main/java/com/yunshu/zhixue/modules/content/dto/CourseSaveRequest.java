package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * A26 / A28 课程新增与编辑请求体（A28 为全量提交：status 必填，由服务层校验）。
 */
@Data
public class CourseSaveRequest {

    @NotEmpty(message = "请至少选择一个所属学科")
    private List<@NotNull(message = "学科 ID 不能为空") Long> subjectIds;

    @NotBlank(message = "请输入课程名称")
    @Size(max = 100, message = "课程名称长度不能超过 100 个字符")
    private String name;

    /** B 站视频链接或 BV 号，服务端解析并规范化为 12 位 bv_id */
    @NotBlank(message = "请输入 B 站视频链接或 BV 号")
    @Size(max = 500, message = "链接长度不能超过 500 个字符")
    private String link;

    @Size(max = 500, message = "封面图地址长度不能超过 500 个字符")
    private String coverImageUrl;

    @Size(max = 50, message = "UP 主长度不能超过 50 个字符")
    private String upName;

    @Size(max = 16, message = "时长长度不能超过 16 个字符")
    private String duration;

    @Size(max = 500, message = "简介长度不能超过 500 个字符")
    private String description;

    @NotNull(message = "请输入排序号")
    @Min(value = 1, message = "排序号最小为 1")
    @Max(value = 999, message = "排序号最大为 999")
    private Integer sortOrder;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
