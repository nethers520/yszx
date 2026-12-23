package com.yunshu.zhixue.modules.questionbank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 刷题题目配图请求体（QuestionAssets）：{ stem, analysis, reference, points, options: { "A": [url] } }。
 *
 * <p>键值约束：options 仅 single / multi 可用且键必须存在于题目 options；reference、points 仅 short 可用。</p>
 */
@Data
public class QuestionAssetsRequest {

    @Size(max = 20, message = "题干配图数量不能超过 20 张")
    private List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址长度不能超过 500 个字符") String> stem;

    @Size(max = 20, message = "解析配图数量不能超过 20 张")
    private List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址长度不能超过 500 个字符") String> analysis;

    @Size(max = 20, message = "参考答案配图数量不能超过 20 张")
    private List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址长度不能超过 500 个字符") String> reference;

    @Size(max = 20, message = "评分要点配图数量不能超过 20 张")
    private List<@NotBlank(message = "图片地址不能为空") @Size(max = 500, message = "图片地址长度不能超过 500 个字符") String> points;

    /** 选项配图：键为选项标识（A~F），值为图片地址列表 */
    private Map<String, List<String>> options;
}
