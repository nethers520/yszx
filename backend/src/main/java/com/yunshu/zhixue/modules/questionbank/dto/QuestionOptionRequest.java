package com.yunshu.zhixue.modules.questionbank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 刷题题目选项（仅单选题、多选题使用）：{ optionKey, content }。
 */
@Data
public class QuestionOptionRequest {

    @NotBlank(message = "选项标识不能为空")
    @Pattern(regexp = "^[A-F]$", message = "选项标识只能为 A～F")
    private String optionKey;

    @NotBlank(message = "选项文本不能为空")
    @Size(max = 500, message = "选项文本长度不能超过 500 个字符")
    private String content;
}
