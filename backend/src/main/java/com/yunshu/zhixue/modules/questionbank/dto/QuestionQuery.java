package com.yunshu.zhixue.modules.questionbank.dto;

import com.yunshu.zhixue.common.dto.PageQuery;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * A31 刷题题目列表查询参数（继承 page / size）。
 */
@Getter
@Setter
public class QuestionQuery extends PageQuery {

    /** 题干关键字（模糊匹配） */
    @Size(max = 100, message = "关键字长度不能超过 100 个字符")
    private String keyword;

    /** 所属学科 ID */
    private Long subjectId;

    /** 所属阶段 ID */
    private Long stageId;

    /** 题型：judge / single / multi / short */
    @Pattern(regexp = "^(judge|single|multi|short)$", message = "题型只能为 judge、single、multi 或 short")
    private String type;

    /** 难度：basic / advanced */
    @Pattern(regexp = "^(basic|advanced)$", message = "难度只能为 basic 或 advanced")
    private String level;

    /** 状态：on=上架，off=下架 */
    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
