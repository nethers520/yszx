package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * 课程-学科关联查询投影（供课程列表批量装配所属学科）。
 */
@Data
public class CourseSubjectItemVO {

    private Long courseId;

    private Long subjectId;

    private String subjectName;
}
