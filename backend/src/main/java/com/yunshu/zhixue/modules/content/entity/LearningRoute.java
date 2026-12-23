package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习路线（learning_routes 表）。
 */
@Data
@TableName("learning_routes")
public class LearningRoute {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学科 ID */
    private Long subjectId;

    /** 路线名称 */
    private String name;

    /** 图标（Emoji，选填） */
    private String icon;

    /** 封面图地址（选填） */
    private String coverImageUrl;

    /** 排序号（升序） */
    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
