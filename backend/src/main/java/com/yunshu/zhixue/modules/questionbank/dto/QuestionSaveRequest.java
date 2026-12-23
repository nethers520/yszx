package com.yunshu.zhixue.modules.questionbank.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * A32 / A34 刷题题目新增与编辑请求体（A34 为全量提交：status 必填，由服务层校验）。
 *
 * <p>按题型的字段组合校验在服务层完成：判断题无选项、单选 2~6 选项且正确选项 1 个、
 * 多选 2~6 选项且正确选项 ≥2 个、简答题必填参考答案与评分要点。</p>
 */
@Data
public class QuestionSaveRequest {

    @NotNull(message = "请选择所属阶段")
    private Long stageId;

    @NotBlank(message = "请选择题型")
    @Pattern(regexp = "^(judge|single|multi|short)$", message = "题型只能为 judge、single、multi 或 short")
    private String type;

    /** 难度：basic / advanced，新增默认 basic */
    @Pattern(regexp = "^(basic|advanced)$", message = "难度只能为 basic 或 advanced")
    private String level;

    @NotBlank(message = "请输入题干")
    @Size(max = 10000, message = "题干长度不能超过 10000 个字符")
    private String stem;

    @NotBlank(message = "请输入解析")
    @Size(max = 10000, message = "解析长度不能超过 10000 个字符")
    private String analysis;

    /** 参考答案（仅简答题必填，其他题型不可传值） */
    @Size(max = 10000, message = "参考答案长度不能超过 10000 个字符")
    private String referenceAnswer;

    /** 评分要点（仅简答题必填，其他题型不可传值） */
    @Size(max = 10000, message = "评分要点长度不能超过 10000 个字符")
    private String scoringPoints;

    /** 选项（仅单选题、多选题必填：2~6 个） */
    @Valid
    private List<QuestionOptionRequest> options;

    /** 正确选项标识：判断题 T/F；单选题 1 个；多选题 ≥2 个 */
    private List<String> correctOptionKeys;

    /** 题目配图 */
    @Valid
    private QuestionAssetsRequest assets;

    @NotNull(message = "请输入排序号")
    @Min(value = 1, message = "排序号最小为 1")
    @Max(value = 999, message = "排序号最大为 999")
    private Integer sortOrder;

    @Pattern(regexp = "^(on|off)$", message = "状态只能为 on 或 off")
    private String status;
}
