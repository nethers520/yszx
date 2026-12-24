package com.yunshu.zhixue.common.vo;

import java.util.List;

/**
 * 批量删除结果：成功删除数量与被跳过的记录明细（存在引用等原因无法删除）。
 */
public record BatchDeleteResultVO(int deletedCount, List<BatchDeleteSkippedVO> skipped) {
}
