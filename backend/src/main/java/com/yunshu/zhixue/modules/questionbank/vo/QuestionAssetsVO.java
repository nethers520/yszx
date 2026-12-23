package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 刷题题目配图（QuestionAssets）：无图片时为空数组 / 空对象。
 */
@Data
public class QuestionAssetsVO {

    private List<String> stem = new ArrayList<>();

    private List<String> analysis = new ArrayList<>();

    /** 仅简答题可能有值 */
    private List<String> reference = new ArrayList<>();

    /** 仅简答题可能有值 */
    private List<String> points = new ArrayList<>();

    /** 仅单选、多选题可能有值：选项标识 → 图片地址列表 */
    private Map<String, List<String>> options = new LinkedHashMap<>();
}
