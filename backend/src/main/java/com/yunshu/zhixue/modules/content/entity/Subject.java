package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学科（subjects 表）。
 */
@Data
@TableName("subjects")
public class Subject {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学科名称（全局唯一） */
    private String name;

    /** 图标（Emoji，选填） */
    private String icon;

    /** AI 面试抽题数 N（1~20，默认 5） */
    private Integer interviewDrawCount;

    /** 排序号（升序） */
    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
