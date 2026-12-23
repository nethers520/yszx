package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面试题（interview_questions 表，挂在学科下）。
 */
@Data
@TableName("interview_questions")
public class InterviewQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学科 ID */
    private Long subjectId;

    /** 题目内容文本 */
    private String content;

    /** 参考答案要点（评分完成后展示于面试报告） */
    private String referencePoints;

    /** 评分要点（供 AI 评分使用） */
    private String scoringPoints;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
