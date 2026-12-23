package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 刷题题目选项（详情响应）：{ optionKey, content, sortOrder }。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionOptionVO {

    private String optionKey;

    private String content;

    private Integer sortOrder;
}
