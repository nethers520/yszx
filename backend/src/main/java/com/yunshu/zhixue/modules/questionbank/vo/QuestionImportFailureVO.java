package com.yunshu.zhixue.modules.questionbank.vo;

/**
 * 题目批量导入失败明细：行号（Excel 行号，表头为第 1 行）、题干摘要、失败原因。
 */
public record QuestionImportFailureVO(Integer rowNumber, String stem, String reason) {
}
