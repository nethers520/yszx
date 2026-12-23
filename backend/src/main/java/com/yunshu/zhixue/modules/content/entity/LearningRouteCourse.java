package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习路线-课程关联（learning_route_courses 表，路线内课程有序引用）。
 */
@Data
@TableName("learning_route_courses")
public class LearningRouteCourse {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学习路线 ID */
    private Long routeId;

    /** 课程 ID */
    private Long courseId;

    /** 课程在路线内的顺序号（升序，从 1 开始） */
    private Integer sortOrder;

    private LocalDateTime createdAt;
}
