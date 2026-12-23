package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课程-学科关联（course_subjects 表，一门课程可归属多个学科）。
 */
@Data
@TableName("course_subjects")
public class CourseSubject {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课程 ID */
    private Long courseId;

    /** 学科 ID */
    private Long subjectId;

    private LocalDateTime createdAt;
}
