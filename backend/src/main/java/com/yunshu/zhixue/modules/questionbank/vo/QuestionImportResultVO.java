package com.yunshu.zhixue.modules.questionbank.vo;

import java.util.List;

/**
 * A69 题目批量导入结果：总条数、成功条数、失败条数与失败明细。
 */
public record QuestionImportResultVO(int totalCount, int successCount, int failCount,
                                     List<QuestionImportFailureVO> failures) {
}
