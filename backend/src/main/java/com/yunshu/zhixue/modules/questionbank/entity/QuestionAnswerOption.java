package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷题题目正确答案项（question_answer_options 表：判断题 1 条 T/F，单选题 1 条，多选题 ≥2 条）。
 */
@Data
@TableName("question_answer_options")
public class QuestionAnswerOption {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 题目 ID */
    private Long questionId;

    /** 正确选项标识：判断题 T=正确 / F=错误；单选、多选为 A~F */
    private String optionKey;

    private LocalDateTime createdAt;
}
