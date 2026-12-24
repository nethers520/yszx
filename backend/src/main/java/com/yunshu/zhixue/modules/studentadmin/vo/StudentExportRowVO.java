package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A48 学员导出行数据（由 Controller 输出为 CSV）。
 */
@Data
public class StudentExportRowVO {

    private String phone;

    private String nickname;

    /** enabled / disabled */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;

    private Integer completedCourseCount;

    private Integer totalAnswers;

    /** 正确率（0～100，四舍五入；无作答记录时为 null） */
    private Integer correctRate;

    private Integer interviewCount;
}
