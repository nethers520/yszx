package com.yunshu.zhixue.modules.questionbank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * A38 / A40 面试题新增与编辑请求体（A40 为全量提交：status 必填，由服务层校验）。
 */
@Data
public class InterviewQuestionSaveRequest {

    @NotNull(message = "请选择所属学科")
    private Long subjectId;

    @NotBlank(message = "请输入题目内容")
    @Size(max = 5000, message = "题目内容长度不能超过 5000 个字符")
    private String content;

    /** 题目内容配图地址列表（顺序即展示顺序） */
    @Size(max = 20, message = "题目配图数量不能超过 20 张")
    private List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址长度不能超过 500 个字符") String> images;

    @NotBlank(message = "请输入参考答案要点")
    @Size(max = 10000, message = "参考答案要点长度不能超过 10000 个字符")
    private String referencePoints;

    @NotBlank(message = "请输入评分要点")
    @Size(max = 10000, message = "评分要点长度不能超过 10000 个字符")
    private String scoringPoints;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
