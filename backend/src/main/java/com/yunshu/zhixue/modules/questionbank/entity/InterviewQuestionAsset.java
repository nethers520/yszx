package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面试题配图（interview_question_assets 表）。
 */
@Data
@TableName("interview_question_assets")
public class InterviewQuestionAsset {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 面试题 ID */
    private Long interviewQuestionId;

    /** 图片地址 */
    private String imageUrl;

    /** 图片展示顺序（升序） */
    private Integer sortOrder;

    private LocalDateTime createdAt;
}
