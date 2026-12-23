package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷题题目选项（question_options 表，仅单选题、多选题有选项记录，2~6 个）。
 */
@Data
@TableName("question_options")
public class QuestionOption {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 题目 ID */
    private Long questionId;

    /** 选项标识：A~F */
    private String optionKey;

    /** 选项文本 */
    private String content;

    /** 展示顺序（A=1、B=2……） */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
