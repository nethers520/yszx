package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

/**
 * A48 学员导出统计投影。
 */
@Data
public class StudentExportStatVO {

    private Long studentId;

    private Integer completedCourseCount;

    private Integer totalAnswers;

    private Integer correctAnswers;

    private Integer interviewCount;
}
