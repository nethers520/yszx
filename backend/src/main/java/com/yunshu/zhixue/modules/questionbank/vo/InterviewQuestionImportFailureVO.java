package com.yunshu.zhixue.modules.questionbank.vo;

/**
 * 面试题批量导入失败明细：行号（Excel 行号，表头为第 1 行）、题干摘要、失败原因。
 */
public record InterviewQuestionImportFailureVO(Integer rowNumber, String content, String reason) {
}
