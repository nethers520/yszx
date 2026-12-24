package com.yunshu.zhixue.modules.questionbank.vo;

import java.util.List;

/**
 * A70 面试题批量导入结果：总条数、成功条数、失败条数与失败明细。
 */
public record InterviewQuestionImportResultVO(int totalCount, int successCount, int failCount,
                                              List<InterviewQuestionImportFailureVO> failures) {
}
