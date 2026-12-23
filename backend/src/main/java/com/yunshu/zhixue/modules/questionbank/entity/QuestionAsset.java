package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷题题目配图（question_assets 表）。
 */
@Data
@TableName("question_assets")
public class QuestionAsset {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 题目 ID */
    private Long questionId;

    /** 所属字段：stem=题干，option=选项，analysis=解析，reference=简答参考答案，points=简答评分要点 */
    private String fieldType;

    /** 所属选项标识（仅 field_type=option 时填写） */
    private String optionKey;

    /** 图片地址 */
    private String imageUrl;

    /** 同一字段内图片展示顺序（升序） */
    private Integer sortOrder;

    private LocalDateTime createdAt;
}
