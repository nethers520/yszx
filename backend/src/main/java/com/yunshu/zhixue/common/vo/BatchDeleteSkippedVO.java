package com.yunshu.zhixue.common.vo;

/**
 * 批量删除被跳过的记录明细：id、名称（可能为空）、跳过原因。
 */
public record BatchDeleteSkippedVO(Long id, String name, String reason) {
}
