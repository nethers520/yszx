package com.yunshu.zhixue.modules.content.vo;

/**
 * 课程批量导入失败明细：行号（Excel 行号，表头为第 1 行）、课程名称、失败原因。
 */
public record CourseImportFailureVO(Integer rowNumber, String courseName, String reason) {
}
