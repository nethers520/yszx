package com.yunshu.zhixue.modules.content.vo;

import java.util.List;

/**
 * A68 课程批量导入结果：总条数、成功条数、失败条数与失败明细。
 */
public record CourseImportResultVO(int totalCount, int successCount, int failCount,
                                   List<CourseImportFailureVO> failures) {
}
