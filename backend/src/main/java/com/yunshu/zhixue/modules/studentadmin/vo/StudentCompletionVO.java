package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A44 学员详情 · 课程完成记录项。
 */
@Data
public class StudentCompletionVO {

    private Long courseId;

    private String courseName;

    /** 所属学科（可多个） */
    private List<StudentSubjectRefVO> subjects;

    private LocalDateTime completedAt;
}
