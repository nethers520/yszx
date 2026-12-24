package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

/**
 * 课程-学科关联查询投影（供学员详情补齐完成记录所属学科）。
 */
@Data
public class StudentSubjectRowVO {

    private Long courseId;

    private Long subjectId;

    private String subjectName;
}
