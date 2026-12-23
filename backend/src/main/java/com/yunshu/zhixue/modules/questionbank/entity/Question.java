package com.yunshu.zhixue.modules.questionbank.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷题题目（questions 表，挂在阶段下）。
 */
@Data
@TableName("questions")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属阶段 ID */
    private Long stageId;

    /** 题型：judge=判断题，single=单选题，multi=多选题，short=简答题 */
    private String type;

    /** 难度：basic=基础，advanced=进阶 */
    private String level;

    /** 题干文本 */
    private String stem;

    /** 解析文本 */
    private String analysis;

    /** 参考答案文本（仅简答题填写） */
    private String referenceAnswer;

    /** 评分要点文本（仅简答题填写，供 AI 批改使用） */
    private String scoringPoints;

    /** 阶段内排序号（升序，练习取题顺序） */
    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
