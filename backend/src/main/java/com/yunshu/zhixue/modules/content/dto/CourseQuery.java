package com.yunshu.zhixue.modules.content.dto;

import com.yunshu.zhixue.common.dto.PageQuery;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * A25 课程列表查询参数（继承 page / size）。
 */
@Getter
@Setter
public class CourseQuery extends PageQuery {

    /** 课程名称关键字（模糊匹配） */
    @Size(max = 100, message = "关键字长度不能超过 100 个字符")
    private String keyword;

    /** 所属学科 ID */
    private Long subjectId;

    /** 状态：on=上架，off=下架 */
    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
